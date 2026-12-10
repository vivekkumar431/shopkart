
package com.shopkart.service;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;

import java.math.BigDecimal;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@Service
public class CouponRedemptionService {

    private final JdbcTemplate jdbc;
    private final CouponService coupons;

    // =====================================================
    // 1. CONSTRUCTOR
    // =====================================================

    public CouponRedemptionService(
            JdbcTemplate jdbc,
            CouponService coupons
    ) {
        this.jdbc = jdbc;
        this.coupons = coupons;
    }

    // =====================================================
    // 2. RESERVE COUPON
    // =====================================================

    @Transactional
    public BigDecimal reserve(
            long orderId,
            long userId,
            String code,
            BigDecimal subtotal
    ) {

        // No coupon applied
        if (code == null || code.isBlank()) {
            return BigDecimal.ZERO;
        }

        // Validate subtotal
        if (subtotal == null || subtotal.signum() <= 0) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid order subtotal"
            );
        }

        // -------------------------------------------------
        // 2.1 Lock order
        // -------------------------------------------------

        Map<String, Object> order = lockOrder(orderId);

        // Validate order ownership
        long orderUserId = ((Number)
                order.get("user_id")).longValue();

        if (orderUserId != userId) {

            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Invalid order owner"
            );
        }

        // -------------------------------------------------
        // 2.2 Check existing coupon reservation
        // -------------------------------------------------

        List<Map<String, Object>> existing =
                jdbc.queryForList("""
                        SELECT *
                        FROM coupon_reservations
                        WHERE order_id = ?
                        FOR UPDATE
                        """,
                        orderId
                );

        if (!existing.isEmpty()) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Coupon already reserved for this order"
            );
        }

        // -------------------------------------------------
        // 2.3 Normalize coupon code
        // -------------------------------------------------

        code = code.trim().toUpperCase(Locale.ROOT);

        // -------------------------------------------------
        // 2.4 Find and lock coupon
        // -------------------------------------------------

        List<Map<String, Object>> rows =
                jdbc.queryForList("""
                        SELECT id
                        FROM coupons
                        WHERE code = ?
                        FOR UPDATE
                        """,
                        code
                );

        if (rows.isEmpty()) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid coupon"
            );
        }

        long couponId = ((Number)
                rows.getFirst().get("id")).longValue();

        // -------------------------------------------------
        // 2.5 Calculate coupon discount
        // -------------------------------------------------

        BigDecimal discount = coupons.calculateDiscount(
                code,
                subtotal
        );

        if (discount == null
                || discount.signum() <= 0
                || discount.compareTo(subtotal) > 0) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Coupon is not applicable to this order"
            );
        }

        // -------------------------------------------------
        // 2.6 Reserve coupon usage
        // -------------------------------------------------

        int updated = jdbc.update("""
                UPDATE coupons
                SET used_count = used_count + 1
                WHERE id = ?
                  AND used_count < usage_limit
                  AND active = TRUE
                  AND starts_at <= CURRENT_TIMESTAMP
                  AND expires_at > CURRENT_TIMESTAMP
                """,
                couponId
        );

        if (updated != 1) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Coupon is unavailable or usage limit reached"
            );
        }

        // -------------------------------------------------
        // 2.7 Create coupon reservation
        // -------------------------------------------------

        jdbc.update("""
                INSERT INTO coupon_reservations (
                    coupon_id,
                    user_id,
                    order_id,
                    discount_amount,
                    status
                )
                VALUES (?, ?, ?, ?, 'RESERVED')
                """,
                couponId,
                userId,
                orderId,
                discount
        );

        return discount;
    }

    // =====================================================
    // 3. REDEEM COUPON
    // =====================================================

    @Transactional
    public void redeem(long orderId) {

        // Always lock order first
        lockOrder(orderId);

        // -------------------------------------------------
        // 3.1 Find and lock coupon reservation
        // -------------------------------------------------

        List<Map<String, Object>> rows =
                jdbc.queryForList("""
                        SELECT *
                        FROM coupon_reservations
                        WHERE order_id = ?
                        FOR UPDATE
                        """,
                        orderId
                );

        // No coupon applied
        if (rows.isEmpty()) {
            return;
        }

        Map<String, Object> reservation =
                rows.getFirst();

        String status = reservation.get("status")
                .toString();

        // -------------------------------------------------
        // 3.2 Prevent duplicate redemption
        // -------------------------------------------------

        if ("REDEEMED".equals(status)) {
            return;
        }

        if (!"RESERVED".equals(status)) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Coupon reservation is no longer valid"
            );
        }

        // -------------------------------------------------
        // 3.3 Record coupon usage
        // -------------------------------------------------

        jdbc.update("""
                INSERT INTO coupon_usages (
                    coupon_id,
                    user_id,
                    order_id,
                    discount_amount
                )
                VALUES (?, ?, ?, ?)
                """,
                reservation.get("coupon_id"),
                reservation.get("user_id"),
                orderId,
                reservation.get("discount_amount")
        );

        // -------------------------------------------------
        // 3.4 Mark coupon as redeemed
        // -------------------------------------------------

        int updated = jdbc.update("""
                UPDATE coupon_reservations
                SET status = 'REDEEMED'
                WHERE order_id = ?
                  AND status = 'RESERVED'
                """,
                orderId
        );

        if (updated != 1) {

            throw new IllegalStateException(
                    "Coupon redemption consistency error"
            );
        }
    }

    // =====================================================
    // 4. RELEASE COUPON
    // =====================================================

    @Transactional
    public void release(long orderId) {

        // Always lock order first
        lockOrder(orderId);

        // -------------------------------------------------
        // 4.1 Find and lock coupon reservation
        // -------------------------------------------------

        List<Map<String, Object>> rows =
                jdbc.queryForList("""
                        SELECT *
                        FROM coupon_reservations
                        WHERE order_id = ?
                        FOR UPDATE
                        """,
                        orderId
                );

        if (rows.isEmpty()) {
            return;
        }

        Map<String, Object> reservation =
                rows.getFirst();

        // Only reserved coupons can be released
        if (!"RESERVED".equals(
                reservation.get("status")
        )) {
            return;
        }

        // -------------------------------------------------
        // 4.2 Restore coupon usage count
        // -------------------------------------------------

        int updated = jdbc.update("""
                UPDATE coupons
                SET used_count = used_count - 1
                WHERE id = ?
                  AND used_count > 0
                """,
                reservation.get("coupon_id")
        );

        if (updated != 1) {

            throw new IllegalStateException(
                    "Coupon usage count consistency error"
            );
        }

        // -------------------------------------------------
        // 4.3 Mark reservation as released
        // -------------------------------------------------

        int released = jdbc.update("""
                UPDATE coupon_reservations
                SET status = 'RELEASED'
                WHERE order_id = ?
                  AND status = 'RESERVED'
                """,
                orderId
        );

        if (released != 1) {

            throw new IllegalStateException(
                    "Coupon release consistency error"
            );
        }
    }

    // =====================================================
    // 5. LOCK ORDER
    // =====================================================

    private Map<String, Object> lockOrder(long orderId) {

        List<Map<String, Object>> orders =
                jdbc.queryForList("""
                        SELECT
                            id,
                            user_id
                        FROM orders
                        WHERE id = ?
                        FOR UPDATE
                        """,
                        orderId
                );

        if (orders.isEmpty()) {

            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Order not found"
            );
        }

        return orders.getFirst();
    }
}
