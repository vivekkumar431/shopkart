
package com.shopkart.service;

import com.shopkart.repository.CatalogRepository;
import com.fasterxml.jackson.databind.JsonNode;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.Map;

@Service
public class RefundService {

    private final CatalogRepository repo;
    private final OrderNotificationService notifications;
    private final NotificationService notificationService;

    // =====================================================
    // 1. CONSTRUCTOR
    // =====================================================

    public RefundService(
            CatalogRepository repo,
            OrderNotificationService notifications,
            NotificationService notificationService
    ) {
        this.repo = repo;
        this.notifications = notifications;
        this.notificationService = notificationService;
    }

    // =====================================================
    // 2. QUEUE REFUND
    // =====================================================

    @Transactional(propagation = Propagation.MANDATORY)
    public void queue(
            long orderId,
            Long returnId,
            String sourceKey,
            BigDecimal amount,
            String reason
    ) {

        // Validate refund amount
        if (amount.signum() <= 0) {
            return;
        }

        // Get and lock order
        var order = repo.one("""
                SELECT *
                FROM orders
                WHERE id = ?
                FOR UPDATE
                """,
                orderId
        );

        // Prevent duplicate refund requests
        if (repo.count("""
                SELECT COUNT(*)
                FROM refunds
                WHERE source_key = ?
                """, sourceKey) > 0) {

            return;
        }

        // Get and lock payment
        var payment = repo.one("""
                SELECT *
                FROM payments
                WHERE id = ?
                FOR UPDATE
                """,
                order.get("payment_id")
        );

        BigDecimal total = PricingService.decimal(
                order.get("total_amount")
        );

        BigDecimal reserved = PricingService.decimal(
                repo.one("""
                        SELECT
                            COALESCE(SUM(amount), 0) AS total
                        FROM refunds
                        WHERE order_id = ?
                        """,
                        orderId
                ).get("total")
        );

        // Prevent excess refund
        if (reserved.add(amount).compareTo(total) > 0) {

            throw ShoppingService.conflict(
                    "Refund exceeds original order amount"
            );
        }

        boolean online = "RAZORPAY".equals(
                payment.get("payment_method")
        );

        // Validate online payment status
        if (online
                && !"CAPTURED".equals(payment.get("status"))) {

            throw ShoppingService.conflict(
                    "Payment is not captured"
            );
        }

        // Validate COD payment status
        if (!online
                && !"PAID".equals(order.get("payment_status"))
                && !"PARTIALLY_REFUNDED".equals(
                        order.get("payment_status")
                )) {

            throw ShoppingService.conflict(
                    "COD payment has not been collected"
            );
        }

        // Create refund request
        repo.update("""
                INSERT INTO refunds (
                    order_id,
                    payment_id,
                    return_id,
                    source_key,
                    gateway_payment_id,
                    amount,
                    refund_method,
                    reason,
                    status
                )
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)
                """,
                orderId,
                payment.get("id"),
                returnId,
                sourceKey,
                payment.get("razorpay_payment_id"),
                amount,
                online ? "RAZORPAY" : "MANUAL",
                reason,
                online ? "QUEUED" : "MANUAL_REQUIRED"
        );
    }

    // =====================================================
    // 3. APPLY RAZORPAY REFUND RESULT
    // =====================================================

    @Transactional
    public void applyGatewayResult(
            long refundId,
            JsonNode result
    ) {

        // Get refund details
        var refund = repo.one("""
                SELECT *
                FROM refunds
                WHERE id = ?
                """,
                refundId
        );

        // Lock associated order if available
        if (refund.get("order_id") != null) {

            repo.one("""
                    SELECT id
                    FROM orders
                    WHERE id = ?
                    FOR UPDATE
                    """,
                    refund.get("order_id")
            );
        }

        // Lock refund record
        refund = repo.one("""
                SELECT *
                FROM refunds
                WHERE id = ?
                FOR UPDATE
                """,
                refundId
        );

        // Prevent duplicate refund processing
        if ("PROCESSED".equals(refund.get("status"))) {
            return;
        }

        // Validate refund amount
        long expected = RazorpayService.toPaise(
                PricingService.decimal(
                        refund.get("amount")
                )
        );

        String expectedPayment = String.valueOf(
                refund.get("gateway_payment_id")
        );

        String gatewayId = result.path("id").asText();

        // Validate Razorpay refund response
        if (gatewayId.isBlank()

                || !expectedPayment.equals(
                        result.path("payment_id").asText()
                )

                || result.path("amount").asLong(-1) != expected

                || !"INR".equals(
                        result.path("currency").asText()
                )

                || !("SKR-" + refundId).equals(
                        result.path("receipt").asText()
                )) {

            throw new IllegalStateException(
                    "Refund gateway reference mismatch"
            );
        }

        // Convert gateway status to local status
        String status = switch (
                result.path("status").asText()
        ) {
            case "processed" -> "PROCESSED";
            case "failed" -> "FAILED";
            default -> "PENDING";
        };

        // Update refund gateway details
        repo.update("""
                UPDATE refunds
                SET
                    gateway_refund_id = ?,
                    status = ?
                WHERE id = ?
                """,
                gatewayId,
                status,
                refundId
        );

        // Complete successful refund
        if ("PROCESSED".equals(status)) {
            complete(refund);
        }
    }

    // =====================================================
    // 4. COMPLETE SUCCESSFUL REFUND
    // =====================================================

    private void complete(
            Map<String, Object> refund
    ) {

        // -------------------------------------------------
        // 4.1 Get refund ID
        // -------------------------------------------------

        long refundId = ShoppingService.number(
                refund,
                "id"
        );

        // -------------------------------------------------
        // 4.2 Mark refund as processed
        // -------------------------------------------------

        repo.update("""
                UPDATE refunds
                SET
                    status = 'PROCESSED',
                    processed_at = CURRENT_TIMESTAMP
                WHERE id = ?
                """,
                refundId
        );

        // -------------------------------------------------
        // 4.3 Handle refund without an order
        // -------------------------------------------------

        if (refund.get("order_id") == null) {

            repo.update("""
                    UPDATE payment_exceptions
                    SET status = 'REFUNDED'
                    WHERE razorpay_payment_id = ?
                    """,
                    refund.get("gateway_payment_id")
            );

            return;
        }

        // -------------------------------------------------
        // 4.4 Get order ID and refund amount
        // -------------------------------------------------

        long orderId = ShoppingService.number(
                refund,
                "order_id"
        );

        BigDecimal amount = PricingService.decimal(
                refund.get("amount")
        );

        // -------------------------------------------------
        // 4.5 Update total refunded amount
        // -------------------------------------------------

        repo.update("""
                UPDATE orders
                SET refunded_amount = refunded_amount + ?
                WHERE id = ?
                """,
                amount,
                orderId
        );

        // -------------------------------------------------
        // 4.6 Update order payment status
        // -------------------------------------------------

        repo.update("""
                UPDATE orders
                SET payment_status = CASE
                    WHEN refunded_amount >= total_amount
                        THEN 'REFUNDED'
                    ELSE 'PARTIALLY_REFUNDED'
                END
                WHERE id = ?
                """,
                orderId
        );

        // -------------------------------------------------
        // 4.7 Update return and order item
        // -------------------------------------------------

        if (refund.get("return_id") != null) {

            repo.update("""
                    UPDATE order_items i
                    JOIN returns r
                        ON r.order_item_id = i.id
                    SET i.refunded_amount =
                        i.refunded_amount + ?
                    WHERE r.id = ?
                    """,
                    amount,
                    refund.get("return_id")
            );

            repo.update("""
                    UPDATE returns
                    SET status = 'REFUNDED'
                    WHERE id = ?
                    """,
                    refund.get("return_id")
            );
        }

        // -------------------------------------------------
        // 4.8 Existing refund email notification
        // -------------------------------------------------

        notifications.queue(
                orderId,
                "REFUND-" + refundId,
                "ShopKart refund processed",
                "Your refund of INR " + amount
                        + " has been processed."
        );

        // -------------------------------------------------
        // 4.9 Get customer user ID
        // -------------------------------------------------

        var order = repo.one("""
                SELECT user_id
                FROM orders
                WHERE id = ?
                """,
                orderId
        );

        long userId = ShoppingService.number(
                order,
                "user_id"
        );

        // -------------------------------------------------
        // 4.10 PHASE 10: NEW IN-APP NOTIFICATION
        // -------------------------------------------------

        notificationService.notifyUser(
                userId,
                "Refund processed",
                "Your refund for order #" + orderId
                        + " is processed.",
                "REFUND",
                false
        );
    }

    // =====================================================
    // 5. CONFIRM MANUAL REFUND
    // =====================================================

    @Transactional
    public void confirmManual(
            long refundId,
            String payoutReference
    ) {

        // Get refund details
        var refund = repo.one("""
                SELECT *
                FROM refunds
                WHERE id = ?
                """,
                refundId
        );

        // Lock associated order
        repo.one("""
                SELECT id
                FROM orders
                WHERE id = ?
                FOR UPDATE
                """,
                refund.get("order_id")
        );

        // Lock refund record
        refund = repo.one("""
                SELECT *
                FROM refunds
                WHERE id = ?
                FOR UPDATE
                """,
                refundId
        );

        // Prevent duplicate refund confirmation
        if ("PROCESSED".equals(refund.get("status"))) {
            return;
        }

        // Validate manual refund status
        if (!"MANUAL_REQUIRED".equals(
                refund.get("status")
        )) {

            throw ShoppingService.conflict(
                    "Not a manual refund"
            );
        }

        // Update manual payout reference
        repo.update("""
                UPDATE refunds
                SET gateway_refund_id = ?
                WHERE id = ?
                """,
                "MANUAL-" + payoutReference,
                refundId
        );

        // Complete manual refund
        complete(refund);
    }
}
