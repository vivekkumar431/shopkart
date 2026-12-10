
package com.shopkart.service;

import com.shopkart.repository.CatalogRepository;
import com.fasterxml.jackson.databind.JsonNode;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

@Service
public class PaymentTransactionService {

    private final CatalogRepository repo;
    private final ShoppingService shopping;
    private final OrderNotificationService notifications;
    private final NotificationService notificationService;

    @Value("${app.payment.cod-enabled}")
    private boolean codEnabled;

    @Value("${app.payment.cod-max-amount}")
    private BigDecimal codMaxAmount;

    // =====================================================
    // 1. CONSTRUCTOR
    // =====================================================

    public PaymentTransactionService(
            CatalogRepository repo,
            ShoppingService shopping,
            OrderNotificationService notifications,
            NotificationService notificationService
    ) {
        this.repo = repo;
        this.shopping = shopping;
        this.notifications = notifications;
        this.notificationService = notificationService;
    }

    // =====================================================
    // 2. GET CHECKOUT SESSION
    // =====================================================

    private Map<String, Object> checkout(
            long userId,
            String checkoutId
    ) {
        var rows = repo.list("""
                SELECT *,
                    expires_at > CURRENT_TIMESTAMP AS unexpired
                FROM checkout_sessions
                WHERE id = ?
                  AND user_id = ?
                FOR UPDATE
                """, checkoutId, userId);

        if (rows.isEmpty()) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Checkout not found"
            );
        }

        return rows.getFirst();
    }

    // =====================================================
    // 3. CHECK ACTIVE CHECKOUT
    // =====================================================

    private boolean active(Map<String, Object> row) {

        Object value = row.get("unexpired");

        boolean unexpired = Boolean.TRUE.equals(value)
                || (value instanceof Number n
                && n.intValue() == 1);

        return unexpired
                && "RESERVED".equals(row.get("status"));
    }

    // =====================================================
    // 4. GET CHECKOUT AMOUNT
    // =====================================================

    private BigDecimal amount(Map<String, Object> row) {

        return PricingService.decimal(
                row.get("total_amount")
        );
    }

    // =====================================================
    // 5. GET PAYMENT RECORDS
    // =====================================================

    private List<Map<String, Object>> payments(
            String checkoutId
    ) {
        return repo.list("""
                SELECT *
                FROM payments
                WHERE checkout_id = ?
                FOR UPDATE
                """, checkoutId);
    }

    // =====================================================
    // 6. BEGIN ONLINE PAYMENT
    // =====================================================

    @Transactional
    public Map<String, Object> beginOnline(
            long userId,
            String checkoutId
    ) {
        shopping.lockCart(userId);

        var session = checkout(userId, checkoutId);

        var existing = payments(checkoutId);

        if (!existing.isEmpty()) {

            var payment = existing.getFirst();

            if (!"RAZORPAY".equals(
                    payment.get("payment_method")
            )) {
                throw ShoppingService.conflict(
                        "Checkout already uses COD"
                );
            }

            if (!active(session)) {
                throw ShoppingService.conflict(
                        "Checkout is no longer active"
                );
            }

            var result = new LinkedHashMap<>(payment);

            result.put("newAttempt", false);

            return result;
        }

        if (!active(session)) {
            throw ShoppingService.conflict(
                    "Checkout expired. Reserve stock again."
            );
        }

        if (amount(session).signum() <= 0) {
            throw ShoppingService.bad(
                    "Online payment requires a positive amount"
            );
        }

        repo.update("""
                INSERT INTO payments (
                    checkout_id,
                    user_id,
                    payment_method,
                    amount,
                    currency,
                    status
                )
                VALUES (
                    ?, ?, 'RAZORPAY', ?, 'INR', 'CREATING'
                )
                """,
                checkoutId,
                userId,
                amount(session)
        );

        var result = new LinkedHashMap<>(
                payments(checkoutId).getFirst()
        );

        result.put("newAttempt", true);

        return result;
    }

    // =====================================================
    // 7. ATTACH RAZORPAY ORDER
    // =====================================================

    @Transactional
    public void attachGatewayOrder(
            String checkoutId,
            String gatewayOrderId
    ) {
        repo.update("""
                UPDATE payments
                SET
                    razorpay_order_id = ?,
                    status = 'PENDING'
                WHERE checkout_id = ?
                  AND status IN (
                      'CREATING',
                      'CREATION_UNKNOWN'
                  )
                  AND razorpay_order_id IS NULL
                """,
                gatewayOrderId,
                checkoutId
        );
    }

    // =====================================================
    // 8. MARK PAYMENT CREATION UNKNOWN
    // =====================================================

    @Transactional
    public void markCreationUnknown(String checkoutId) {

        repo.update("""
                UPDATE payments
                SET status = 'CREATION_UNKNOWN'
                WHERE checkout_id = ?
                  AND status = 'CREATING'
                """,
                checkoutId
        );
    }

    // =====================================================
    // 9. RECORD PAYMENT EXCEPTION
    // =====================================================

    private void recordException(
            JsonNode payment,
            String reason
    ) {
        repo.update("""
                INSERT INTO payment_exceptions (
                    razorpay_payment_id,
                    razorpay_order_id,
                    amount,
                    reason
                )
                VALUES (?, ?, ?, ?)
                ON DUPLICATE KEY UPDATE
                    razorpay_payment_id = razorpay_payment_id
                """,
                payment.path("id").asText(),
                payment.path("order_id").asText(),
                BigDecimal.valueOf(
                        payment.path("amount").asLong(),
                        2
                ),
                reason
        );
    }

    // =====================================================
    // 10. ACCEPT CAPTURED RAZORPAY PAYMENT
    // =====================================================

    @Transactional
    public Map<String, Object> acceptCaptured(
            JsonNode gatewayPayment
    ) {
        if (!"captured".equals(
                gatewayPayment.path("status").asText()
        )) {
            return Map.of(
                    "status",
                    "PENDING"
            );
        }

        String gatewayOrderId =
                gatewayPayment.path("order_id").asText();

        String gatewayPaymentId =
                gatewayPayment.path("id").asText();

        var matches = repo.list("""
                SELECT
                    checkout_id,
                    user_id
                FROM payments
                WHERE razorpay_order_id = ?
                """,
                gatewayOrderId
        );

        if (matches.isEmpty()) {

            recordException(
                    gatewayPayment,
                    "Unknown gateway order"
            );

            return Map.of(
                    "status",
                    "REVIEW_REQUIRED"
            );
        }

        var match = matches.getFirst();

        long userId = ShoppingService.number(
                match,
                "user_id"
        );

        String checkoutId =
                match.get("checkout_id").toString();

        // Maintain consistent database lock order.
        long cartId = shopping.lockCart(userId);

        var session = checkout(userId, checkoutId);

        var payment = payments(checkoutId).getFirst();

        // Prevent duplicate payment processing.
        if ("CAPTURED".equals(payment.get("status"))) {

            if (gatewayPaymentId.equals(
                    payment.get("razorpay_payment_id")
            )) {
                return confirmation(checkoutId);
            }

            recordException(
                    gatewayPayment,
                    "Additional captured payment"
            );

            return Map.of(
                    "status",
                    "REVIEW_REQUIRED"
            );
        }

        long expectedPaise = RazorpayService.toPaise(
                PricingService.decimal(
                        payment.get("amount")
                )
        );

        // Verify payment amount and currency.
        if (gatewayPayment.path("amount").asLong(-1)
                != expectedPaise

                || !"INR".equals(
                gatewayPayment.path("currency").asText()
        )) {

            recordException(
                    gatewayPayment,
                    "Payment amount or currency mismatch"
            );

            repo.update("""
                    UPDATE payments
                    SET status = 'REVIEW_REQUIRED'
                    WHERE checkout_id = ?
                    """,
                    checkoutId
            );

            return Map.of(
                    "status",
                    "REVIEW_REQUIRED"
            );
        }

        // Verify checkout reservation.
        if (!active(session)) {

            recordException(
                    gatewayPayment,
                    "Payment captured after reservation expiry"
            );

            repo.update("""
                    UPDATE payments
                    SET
                        status = 'REVIEW_REQUIRED',
                        razorpay_payment_id = ?
                    WHERE checkout_id = ?
                    """,
                    gatewayPaymentId,
                    checkoutId
            );

            return Map.of(
                    "status",
                    "REVIEW_REQUIRED"
            );
        }

        // Update successful payment.
        repo.update("""
                UPDATE payments
                SET
                    status = 'CAPTURED',
                    razorpay_payment_id = ?
                WHERE checkout_id = ?
                """,
                gatewayPaymentId,
                checkoutId
        );

        // Create order only once.
        createOrder(
                session,
                payment,
                cartId,
                "RAZORPAY",
                "PAID"
        );

        return confirmation(checkoutId);
    }

    // =====================================================
    // 11. PLACE CASH ON DELIVERY ORDER
    // =====================================================

    @Transactional
    public Map<String, Object> placeCod(
            long userId,
            String checkoutId
    ) {
        long cartId = shopping.lockCart(userId);

        var session = checkout(userId, checkoutId);

        var existing = payments(checkoutId);

        if (!existing.isEmpty()) {

            if ("COD_PENDING".equals(
                    existing.getFirst().get("status")
            )) {
                return confirmation(checkoutId);
            }

            throw ShoppingService.conflict(
                    "Payment already initiated"
            );
        }

        if (!active(session)) {
            throw ShoppingService.conflict(
                    "Checkout expired"
            );
        }

        // Validate COD availability.
        if (!codEnabled
                || amount(session).compareTo(codMaxAmount) > 0) {

            throw ShoppingService.bad(
                    "Cash on Delivery is unavailable"
            );
        }

        // Create COD payment record.
        repo.update("""
                INSERT INTO payments (
                    checkout_id,
                    user_id,
                    payment_method,
                    amount,
                    currency,
                    status
                )
                VALUES (
                    ?, ?, 'COD', ?, 'INR', 'COD_PENDING'
                )
                """,
                checkoutId,
                userId,
                amount(session)
        );

        // Create COD order.
        createOrder(
                session,
                payments(checkoutId).getFirst(),
                cartId,
                "COD",
                "PENDING"
        );

        return confirmation(checkoutId);
    }

    // =====================================================
    // 12. CREATE ORDER
    // =====================================================

    private void createOrder(
            Map<String, Object> session,
            Map<String, Object> payment,
            long cartId,
            String method,
            String paymentStatus
    ) {
        String checkoutId =
                session.get("id").toString();

        String orderNumber = "SK-" + UUID.randomUUID()
                .toString()
                .replace("-", "")
                .toUpperCase(Locale.ROOT);

        // -------------------------------------------------
        // 12.1 Create order record
        // -------------------------------------------------

        repo.update("""
                INSERT INTO orders (
                    order_number,
                    checkout_id,
                    user_id,
                    payment_id,
                    shipping_address_json,
                    billing_address_json,
                    subtotal,
                    discount,
                    gst_amount,
                    shipping_charge,
                    total_amount,
                    coupon_code,
                    payment_method,
                    payment_status,
                    order_status
                )
                SELECT
                    ?,
                    id,
                    user_id,
                    ?,
                    shipping_address_json,
                    billing_address_json,
                    subtotal,
                    discount,
                    gst_amount,
                    shipping_charge,
                    total_amount,
                    coupon_code,
                    ?,
                    ?,
                    'CONFIRMED'
                FROM checkout_sessions
                WHERE id = ?
                """,
                orderNumber,
                payment.get("id"),
                method,
                paymentStatus,
                checkoutId
        );

        // -------------------------------------------------
        // 12.2 Get generated order ID
        // -------------------------------------------------

        long orderId = ShoppingService.number(
                repo.one("""
                        SELECT id
                        FROM orders
                        WHERE checkout_id = ?
                        """,
                        checkoutId
                ),
                "id"
        );

        // -------------------------------------------------
        // 12.3 Create order items
        // -------------------------------------------------

        repo.update("""
                INSERT INTO order_items (
                    order_id,
                    variant_id,
                    product_name,
                    sku,
                    quantity,
                    unit_price,
                    discount_amount,
                    gst_rate,
                    gst_amount,
                    line_total
                )
                SELECT
                    ?,
                    variant_id,
                    product_name,
                    sku,
                    quantity,
                    unit_price,
                    discount_amount,
                    gst_rate,
                    gst_amount,
                    line_total
                FROM checkout_items
                WHERE checkout_id = ?
                """,
                orderId,
                checkoutId
        );

        // -------------------------------------------------
        // 12.4 Get inventory reservations
        // -------------------------------------------------

        var reservations = repo.list("""
                SELECT *
                FROM inventory_reservations
                WHERE checkout_id = ?
                  AND status = 'ACTIVE'
                ORDER BY variant_id
                FOR UPDATE
                """,
                checkoutId
        );

        var items = repo.list("""
                SELECT
                    variant_id,
                    quantity
                FROM checkout_items
                WHERE checkout_id = ?
                ORDER BY variant_id
                """,
                checkoutId
        );

        // -------------------------------------------------
        // 12.5 Validate reservations
        // -------------------------------------------------

        if (items.isEmpty()
                || items.size() != reservations.size()) {

            throw new IllegalStateException(
                    "Reservation mismatch"
            );
        }

        // -------------------------------------------------
        // 12.6 Process inventory and cart items
        // -------------------------------------------------

        for (int index = 0;
             index < reservations.size();
             index++) {

            var reservation = reservations.get(index);

            long variantId = ShoppingService.number(
                    reservation,
                    "variant_id"
            );

            long quantity = ShoppingService.number(
                    reservation,
                    "quantity"
            );

            var item = items.get(index);

            // Verify reserved item and quantity.
            if (variantId != ShoppingService.number(
                    item,
                    "variant_id"
            ) || quantity != ShoppingService.number(
                    item,
                    "quantity"
            )) {

                throw new IllegalStateException(
                        "Reserved item mismatch"
                );
            }

            // Lock inventory record.
            var inventory = repo.one("""
                    SELECT
                        quantity,
                        reserved_quantity
                    FROM inventory
                    WHERE variant_id = ?
                    FOR UPDATE
                    """,
                    variantId
            );

            // Verify inventory availability.
            if (ShoppingService.number(
                    inventory,
                    "quantity"
            ) < quantity

                    || ShoppingService.number(
                    inventory,
                    "reserved_quantity"
            ) < quantity) {

                throw new IllegalStateException(
                        "Inventory consistency error"
                );
            }

            // Deduct inventory.
            repo.update("""
                    UPDATE inventory
                    SET
                        quantity = quantity - ?,
                        reserved_quantity =
                            reserved_quantity - ?
                    WHERE variant_id = ?
                    """,
                    quantity,
                    quantity,
                    variantId
            );

            // Mark reservation consumed.
            repo.update("""
                    UPDATE inventory_reservations
                    SET status = 'CONSUMED'
                    WHERE id = ?
                    """,
                    reservation.get("id")
            );

            // Remove fully purchased cart items.
            repo.update("""
                    DELETE FROM cart_items
                    WHERE cart_id = ?
                      AND variant_id = ?
                      AND quantity <= ?
                    """,
                    cartId,
                    variantId,
                    quantity
            );

            // Reduce remaining cart item quantity.
            repo.update("""
                    UPDATE cart_items
                    SET quantity = quantity - ?
                    WHERE cart_id = ?
                      AND variant_id = ?
                    """,
                    quantity,
                    cartId,
                    variantId
            );
        }

        // -------------------------------------------------
        // 12.7 Complete checkout session
        // -------------------------------------------------

        repo.update("""
                UPDATE checkout_sessions
                SET status = 'COMPLETED'
                WHERE id = ?
                """,
                checkoutId
        );

        // -------------------------------------------------
        // 12.8 Create order status history
        // -------------------------------------------------

        repo.update("""
                INSERT INTO order_status_history (
                    order_id,
                    old_status,
                    new_status,
                    remarks,
                    performed_by
                )
                VALUES (
                    ?,
                    NULL,
                    'CONFIRMED',
                    'Order successfully created',
                    'SYSTEM'
                )
                """,
                orderId
        );

        // -------------------------------------------------
        // 12.9 Existing order email notification
        // -------------------------------------------------

        notifications.queue(
                orderId,
                "CONFIRMED-" + orderId,
                "ShopKart order confirmed",
                "Thank you for shopping with ShopKart."
                        + "\nYour order has been confirmed."
        );

        // -------------------------------------------------
        // 12.10 PHASE 10: NEW IN-APP NOTIFICATION
        // -------------------------------------------------

        long userId = ShoppingService.number(
                session,
                "user_id"
        );

        notificationService.notifyUser(
                userId,
                "Order confirmed",
                "Your ShopKart order #" + orderId
                        + " is confirmed.",
                "ORDER",
                false
        );
    }

    // =====================================================
    // 13. GET ORDER CONFIRMATION
    // =====================================================

    public Map<String, Object> confirmation(
            String checkoutId
    ) {
        var order = repo.one("""
                SELECT
                    id,
                    order_number,
                    total_amount,
                    payment_method,
                    payment_status,
                    order_status,
                    created_at
                FROM orders
                WHERE checkout_id = ?
                """,
                checkoutId
        );

        return Map.of(
                "status",
                "CONFIRMED",
                "order",
                order
        );
    }
}
