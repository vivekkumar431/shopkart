package com.shopkart.service;

import com.shopkart.repository.CatalogRepository;
import com.shopkart.enums.OrderStatus;
import com.shopkart.util.OrderTransitions;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class OrderService {
    private final CatalogRepository repo;
    private final InventoryRestorationService inventory;
    private final RefundService refunds;
    private final OrderNotificationService notifications;

    public OrderService(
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
    public void updateStatus(
            long orderId,
            OrderStatus next,
            String remarks,
            String actor) {
        var order = repo.one("""
                SELECT * FROM orders
                WHERE id = ? FOR UPDATE
                """, orderId);
        var current = OrderStatus.valueOf(
                order.get("order_status").toString());
        if (current == next) {
            return;
        }
        if (next == OrderStatus.CANCELLED
                || next == OrderStatus.SHIPPED) {
            throw ShoppingService.bad(
                    "Use cancellation or shipment API");
        }
        if (!OrderTransitions.allowed(current, next)) {
            throw ShoppingService.conflict(
                    "Invalid order status transition");
        }
        repo.update("""
                UPDATE orders
                SET order_status = ?
                WHERE id = ?
                """, next.name(), orderId);
        if (next == OrderStatus.OUT_FOR_DELIVERY) {
            repo.update("""
                    UPDATE shipments
                    SET status = 'OUT_FOR_DELIVERY'
                    WHERE order_id = ?
                    """, orderId);
        }
        if (next == OrderStatus.DELIVERED) {
            repo.update("""
                    UPDATE orders
                    SET delivered_at = CURRENT_TIMESTAMP,
                    payment_status = CASE
                    WHEN payment_method = 'COD'
                    THEN 'PAID'
                    ELSE payment_status
                    END
                    WHERE id = ?
                    """, orderId);
            repo.update("""
                    UPDATE shipments
                    SET status = 'DELIVERED',
                    delivered_at = CURRENT_TIMESTAMP
                    WHERE order_id = ?
                    """, orderId);
        }
        history(
                orderId,
                current.name(),
                next.name(),
                remarks,
                actor);
        notifications.queue(
                orderId,
                "STATUS-" + orderId + "-" + next.name(),
                "ShopKart order update",
                "Your order status is now " + next.name());
    }

    @Transactional
    public void cancel(
            Long userId,
            long orderId,
            String reason,
            String actor) {
        var order = userId == null
                ? repo.one("""
                        SELECT * FROM orders
                        WHERE id = ? FOR UPDATE
                        """, orderId)
                : repo.one("""
                        SELECT * FROM orders
                        WHERE id = ? AND user_id = ?
                        FOR UPDATE
                        """, orderId, userId);
        var current = OrderStatus.valueOf(
                order.get("order_status").toString());
        if (current == OrderStatus.CANCELLED) {
            return;
        }
        if (!OrderTransitions.cancellable(current)) {
            throw ShoppingService.conflict(
                    "Order cannot be cancelled after shipment");
        }
        var items = repo.list("""
                SELECT * FROM order_items
                WHERE order_id = ?
                ORDER BY variant_id
                """, orderId);
        for (var item : items) {
            long itemId = ShoppingService.number(
                    item, "id");
            inventory.restore(
                    "CANCEL-" + itemId,
                    itemId,
                    ShoppingService.number(item, "variant_id"),
                    Math.toIntExact(
                            ShoppingService.number(item, "quantity")),
                    actor);
        }
        boolean paid = "PAID".equals(
                order.get("payment_status"));
        if (paid) {
            refunds.queue(
                    orderId,
                    null,
                    "CANCEL-ORDER-" + orderId,
                    PricingService.decimal(
                            order.get("total_amount")),
                    reason);
        }
        repo.update("""
                UPDATE orders
                SET order_status = 'CANCELLED',
                cancellation_reason = ?,
                cancelled_at = CURRENT_TIMESTAMP,
                payment_status = CASE
                WHEN payment_status = 'PENDING'
                THEN 'CANCELLED'
                ELSE payment_status
                END
                WHERE id = ?
                """, reason, orderId);
        history(
                orderId,
                current.name(),
                "CANCELLED",
                reason,
                actor);
        notifications.queue(
                orderId,
                "CANCELLED-" + orderId,
                "ShopKart order cancelled", "Your order has been cancelled."
                        + (paid ? " Refund has been requested." : ""));
    }

    public void history(
            long orderId,
            String oldStatus,
            String newStatus,
            String remarks,
            String actor) {
        repo.update("""
                INSERT INTO order_status_history(
                order_id,
                old_status,
                new_status,
                remarks,
                performed_by
                )
                VALUES (?, ?, ?, ?, ?)
                """,
                orderId,
                oldStatus,
                newStatus,
                remarks,
                actor);
    }
}
