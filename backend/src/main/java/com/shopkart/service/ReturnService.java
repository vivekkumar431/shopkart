package com.shopkart.service;

import com.shopkart.repository.CatalogRepository;
import com.shopkart.dto.order.OrderDtos.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.beans.factory.annotation.Value;
import java.math.BigDecimal;
import java.math.RoundingMode;

@Service
public class ReturnService {
    private final CatalogRepository repo;
    private final InventoryRestorationService inventory;
    private final RefundService refunds;
    private final OrderNotificationService notifications;
    @Value("${app.order.return-window-days:7}")
    private int returnDays;

    public ReturnService(
            CatalogRepository repo,
            InventoryRestorationService inventory,
            RefundService refunds,
            OrderNotificationService notifications) {
        this.repo = repo;
        this.inventory = inventory;
        this.refunds = refunds;
        this.notifications = notifications;
    }

    @Transactional
    public long request(
            long userId,
            long orderId,
            ReturnRequest request) {
        var order = repo.one("""
                SELECT * FROM orders
                WHERE id = ? AND user_id = ?
                FOR UPDATE
                """, orderId, userId);
        if (!"DELIVERED".equals(
                order.get("order_status"))) {
            throw ShoppingService.conflict(
                    "Order must be delivered first");
        }
        long eligible = repo.count("""
                SELECT COUNT(*) FROM orders
                WHERE id = ?
                AND delivered_at IS NOT NULL
                AND CURRENT_TIMESTAMP <=
                TIMESTAMPADD(DAY, ?, delivered_at)
                """, orderId, returnDays);
        if (eligible == 0) {
            throw ShoppingService.conflict(
                    "Return window has expired");
        }
        var item = repo.one("""
                SELECT * FROM order_items
                WHERE id = ? AND order_id = ?
                FOR UPDATE
                """, request.orderItemId(), orderId);
        long purchased = ShoppingService.number(
                item, "quantity");
        long requested = ShoppingService.number(
                repo.one("""
                        SELECT COALESCE(SUM(quantity), 0) AS total
                        FROM returns
                        WHERE order_item_id = ?
                        AND status <> 'REJECTED'
                        """, request.orderItemId()), "total");
        if (requested + request.quantity() > purchased) {
            throw ShoppingService.bad(
                    "Return quantity exceeds eligible quantity");
        }
        return repo.insert("""
                INSERT INTO returns(
                order_id,
                order_item_id,
                user_id,
                quantity,
                reason,
                status
                )
                VALUES (?, ?, ?, ?, ?, 'REQUESTED')
                """,
                orderId,
                request.orderItemId(),
                userId,
                request.quantity(),
                request.reason());
    }

    private java.util.Map<String, Object> lockReturn(
            long returnId) {
        var row = repo.one("""
                SELECT order_id FROM returns
                WHERE id = ?
                """, returnId);
        repo.one("""
                SELECT id FROM orders
                WHERE id = ? FOR UPDATE
                """, row.get("order_id"));
        return repo.one("""
                SELECT * FROM returns
                WHERE id = ? FOR UPDATE
                """, returnId);
    }

    @Transactional
    public void decide(
            long returnId,
            ReturnDecision decision) {
        var row = lockReturn(returnId);
        if (!"REQUESTED".equals(row.get("status"))) {
            throw ShoppingService.conflict(
                    "Return has already been reviewed");
        }
        repo.update("""
                UPDATE returns
                SET status = ?, admin_remarks = ?
                WHERE id = ?
                """,
                decision.status(),
                decision.remarks(),
                returnId);
        notifications.queue(
                ShoppingService.number(row, "order_id"),
                "RETURN-" + returnId + "-" + decision.status(),
                "ShopKart return update",
                "Your return request is "
                        + decision.status());
    }

    @Transactional
    public void receive(
            long returnId,
            boolean restock,
            String actor) {
        var row = lockReturn(returnId);
        if ("REFUND_PENDING".equals(row.get("status"))
                || "REFUNDED".equals(row.get("status"))) {
            return;
        }
        if (!"APPROVED".equals(row.get("status"))) {
            throw ShoppingService.conflict(
                    "Return must be approved first");
        }
        var item = repo.one("""
                SELECT * FROM order_items
                WHERE id = ? FOR UPDATE
                """, row.get("order_item_id"));
        long itemId = ShoppingService.number(item, "id");
        long orderId = ShoppingService.number(
                row, "order_id");
        int quantity = Math.toIntExact(
                ShoppingService.number(row, "quantity"));
        long purchased = ShoppingService.number(
                item, "quantity");
        long previousReturned = ShoppingService.number(
                item, "returned_quantity");
        long nextReturned = previousReturned + quantity;
        if (nextReturned > purchased) {
            throw new IllegalStateException(
                    "Invalid return quantity");
        }
        BigDecimal lineTotal = PricingService.decimal(
                item.get("line_total"));
        BigDecimal previousValue = lineTotal
                .multiply(BigDecimal.valueOf(previousReturned))
                .divide(
                        BigDecimal.valueOf(purchased),
                        2,
                        RoundingMode.DOWN);
        BigDecimal nextValue = lineTotal
                .multiply(BigDecimal.valueOf(nextReturned))
                .divide(
                        BigDecimal.valueOf(purchased),
                        2,
                        RoundingMode.DOWN);
        BigDecimal refundAmount = nextValue.subtract(previousValue);
        if (restock) {
            inventory.restore(
                    "RETURN-" + returnId,
                    itemId,
                    ShoppingService.number(item, "variant_id"),
                    quantity,
                    actor);
        }
        repo.update("""
                UPDATE order_items
                SET returned_quantity = ?
                WHERE id = ?
                """, nextReturned, itemId);
        refunds.queue(
                orderId,
                returnId,
                "RETURN-REFUND-" + returnId,
                refundAmount,
                "Accepted product return");
        repo.update("""
                UPDATE returns
                SET refund_amount = ?,
                status = ?
                WHERE id = ?
                """,
                refundAmount,
                refundAmount.signum() > 0
                        ? "REFUND_PENDING"
                        : "REFUNDED",
                returnId);
    }
}
