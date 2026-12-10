
package com.shopkart.service;

import com.shopkart.dto.admin.CouponRequest;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.dao.DuplicateKeyException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Map;
import java.util.Locale;

@Service
public class CouponService {

    private final JdbcTemplate jdbc;

    private static final BigDecimal ZERO =
            new BigDecimal("0.00");

    private static final BigDecimal HUNDRED =
            new BigDecimal("100");

    // =====================================================
    // 1. CONSTRUCTOR
    // =====================================================

    public CouponService(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    // =====================================================
    // 2. GET ALL COUPONS
    // =====================================================

    public List<Map<String, Object>> coupons() {

        return jdbc.queryForList("""
                SELECT *
                FROM coupons
                ORDER BY id DESC
                """);
    }

    // =====================================================
    // 3. CREATE OR UPDATE COUPON
    // =====================================================

    @Transactional
    public void save(
            Long id,
            CouponRequest request
    ) {

        validateRequest(request);

        String code = normalizeCode(
                request.code()
        );

        try {

            // ---------------------------------------------
            // 3.1 Create new coupon
            // ---------------------------------------------

            if (id == null) {

                jdbc.update("""
                        INSERT INTO coupons (
                            code,
                            discount_type,
                            discount_value,
                            minimum_order_amount,
                            maximum_discount,
                            usage_limit,
                            starts_at,
                            expires_at,
                            active
                        )
                        VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)
                        """,
                        code,
                        request.discountType(),
                        request.discountValue(),
                        request.minimumOrderAmount(),
                        request.maximumDiscount(),
                        request.usageLimit(),
                        request.startsAt(),
                        request.expiresAt(),
                        request.active()
                );

            } else {

                // -----------------------------------------
                // 3.2 Lock existing coupon
                // -----------------------------------------

                List<Map<String, Object>> rows =
                        jdbc.queryForList("""
                                SELECT id, used_count
                                FROM coupons
                                WHERE id = ?
                                FOR UPDATE
                                """,
                                id
                        );

                if (rows.isEmpty()) {
                    throw notFound();
                }

                long usedCount = ((Number)
                        rows.getFirst()
                                .get("used_count"))
                        .longValue();

                // Prevent usage limit below existing usage

                if (request.usageLimit() < usedCount) {

                    throw new ResponseStatusException(
                            HttpStatus.CONFLICT,
                            "Usage limit cannot be less "
                                    + "than current usage"
                    );
                }

                // -----------------------------------------
                // 3.3 Update existing coupon
                // -----------------------------------------

                jdbc.update("""
                        UPDATE coupons
                        SET
                            code = ?,
                            discount_type = ?,
                            discount_value = ?,
                            minimum_order_amount = ?,
                            maximum_discount = ?,
                            usage_limit = ?,
                            starts_at = ?,
                            expires_at = ?,
                            active = ?
                        WHERE id = ?
                        """,
                        code,
                        request.discountType(),
                        request.discountValue(),
                        request.minimumOrderAmount(),
                        request.maximumDiscount(),
                        request.usageLimit(),
                        request.startsAt(),
                        request.expiresAt(),
                        request.active(),
                        id
                );
            }

        } catch (DuplicateKeyException error) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Coupon code already exists"
            );
        }
    }

    // =====================================================
    // 4. DEACTIVATE COUPON
    // =====================================================

    @Transactional
    public void deactivate(long id) {

        List<Map<String, Object>> rows =
                jdbc.queryForList("""
                        SELECT id
                        FROM coupons
                        WHERE id = ?
                        FOR UPDATE
                        """,
                        id
                );

        if (rows.isEmpty()) {
            throw notFound();
        }

        jdbc.update("""
                UPDATE coupons
                SET active = FALSE
                WHERE id = ?
                """,
                id
        );
    }

    // =====================================================
    // 5. CALCULATE COUPON DISCOUNT
    // =====================================================

    // Used by PricingService.
    // This method does not reserve or consume a coupon.

    public BigDecimal calculateDiscount(
            String code,
            BigDecimal subtotal
    ) {

        validateSubtotal(subtotal);

        Map<String, Object> coupon =
                findAvailableCoupon(
                        code,
                        false
                );

        return calculateCouponDiscount(
                coupon,
                subtotal
        );
    }

    // =====================================================
    // 6. CALCULATE DISCOUNT WITH DATABASE LOCK
    // =====================================================

    // Used during checkout coupon reservation.
    // Must execute inside an existing transaction.

    @Transactional(propagation = Propagation.MANDATORY)
    public BigDecimal calculateLockedDiscount(
            String code,
            BigDecimal subtotal
    ) {

        validateSubtotal(subtotal);

        Map<String, Object> coupon =
                findAvailableCoupon(
                        code,
                        true
                );

        return calculateCouponDiscount(
                coupon,
                subtotal
        );
    }

    // =====================================================
    // 7. FIND AVAILABLE COUPON
    // =====================================================

    private Map<String, Object> findAvailableCoupon(
            String code,
            boolean lock
    ) {

        String normalizedCode =
                normalizeCode(code);

        String sql = """
                SELECT *
                FROM coupons
                WHERE code = ?
                  AND active = TRUE
                  AND starts_at <= CURRENT_TIMESTAMP
                  AND expires_at > CURRENT_TIMESTAMP
                  AND used_count < usage_limit
                """;

        // Use current locking read during reservation

        if (lock) {
            sql += " FOR UPDATE";
        }

        List<Map<String, Object>> rows =
                jdbc.queryForList(
                        sql,
                        normalizedCode
                );

        if (rows.isEmpty()) {

            throw badRequest(
                    "Invalid, expired or unavailable coupon"
            );
        }

        return rows.getFirst();
    }

    // =====================================================
    // 8. COMMON DISCOUNT CALCULATION
    // =====================================================

    private BigDecimal calculateCouponDiscount(
            Map<String, Object> coupon,
            BigDecimal subtotal
    ) {

        // ---------------------------------------------
        // 8.1 Validate minimum order amount
        // ---------------------------------------------

        BigDecimal minimum = optionalDecimal(
                coupon.get("minimum_order_amount")
        );

        if (minimum != null
                && subtotal.compareTo(minimum) < 0) {

            throw badRequest(
                    "Minimum order amount not reached"
            );
        }

        // ---------------------------------------------
        // 8.2 Get coupon discount value
        // ---------------------------------------------

        BigDecimal value = optionalDecimal(
                coupon.get("discount_value")
        );

        if (value == null || value.signum() <= 0) {

            throw badRequest(
                    "Invalid coupon discount value"
            );
        }

        String discountType = String.valueOf(
                coupon.get("discount_type")
        );

        BigDecimal discount;

        // ---------------------------------------------
        // 8.3 Percentage discount
        // ---------------------------------------------

        if ("PERCENTAGE".equals(discountType)) {

            if (value.compareTo(HUNDRED) > 0) {

                throw badRequest(
                        "Percentage cannot exceed 100"
                );
            }

            discount = subtotal.multiply(value)
                    .divide(
                            HUNDRED,
                            2,
                            RoundingMode.HALF_UP
                    );

        } else if ("FIXED".equals(discountType)) {

            // -----------------------------------------
            // 8.4 Fixed discount
            // -----------------------------------------

            discount = value;

        } else {

            throw badRequest(
                    "Invalid coupon discount type"
            );
        }

        // ---------------------------------------------
        // 8.5 Apply maximum discount limit
        // ---------------------------------------------

        BigDecimal maximum = optionalDecimal(
                coupon.get("maximum_discount")
        );

        if (maximum != null) {

            discount = discount.min(maximum);
        }

        // ---------------------------------------------
        // 8.6 Prevent excessive or negative discount
        // ---------------------------------------------

        discount = discount
                .min(subtotal)
                .max(ZERO)
                .setScale(
                        2,
                        RoundingMode.HALF_UP
                );

        if (discount.signum() <= 0) {

            throw badRequest(
                    "Coupon is not applicable to this order"
            );
        }

        return discount;
    }

    // =====================================================
    // 9. VALIDATE COUPON REQUEST
    // =====================================================

    private void validateRequest(
            CouponRequest request
    ) {

        if (request == null) {

            throw badRequest(
                    "Coupon request is required"
            );
        }

        // Validate coupon code

        normalizeCode(request.code());

        // Validate coupon dates

        if (request.startsAt() == null
                || request.expiresAt() == null
                || !request.expiresAt()
                        .isAfter(request.startsAt())) {

            throw badRequest(
                    "Invalid coupon date range"
            );
        }

        // Validate discount type

        if (!"PERCENTAGE".equals(
                request.discountType()
        ) && !"FIXED".equals(
                request.discountType()
        )) {

            throw badRequest(
                    "Invalid discount type"
            );
        }

        // Validate discount value

        if (request.discountValue() == null
                || request.discountValue().signum() <= 0) {

            throw badRequest(
                    "Discount value must be greater than zero"
            );
        }

        // Validate percentage

        if ("PERCENTAGE".equals(
                request.discountType()
        ) && request.discountValue()
                .compareTo(HUNDRED) > 0) {

            throw badRequest(
                    "Percentage cannot exceed 100"
            );
        }

        // Validate minimum order amount

        if (request.minimumOrderAmount() == null
                || request.minimumOrderAmount()
                        .signum() < 0) {

            throw badRequest(
                    "Invalid minimum order amount"
            );
        }

        // Validate maximum discount

        if (request.maximumDiscount() != null
                && request.maximumDiscount()
                        .signum() <= 0) {

            throw badRequest(
                    "Maximum discount must be greater than zero"
            );
        }

        // Validate usage limit

        Number usageLimit = request.usageLimit();

        if (usageLimit == null
                || usageLimit.longValue() <= 0) {

            throw badRequest(
                    "Usage limit must be greater than zero"
            );
        }
    }

    // =====================================================
    // 10. VALIDATE SUBTOTAL
    // =====================================================

    private void validateSubtotal(
            BigDecimal subtotal
    ) {

        if (subtotal == null
                || subtotal.signum() <= 0) {

            throw badRequest(
                    "Invalid subtotal"
            );
        }
    }

    // =====================================================
    // 11. NORMALIZE COUPON CODE
    // =====================================================

    private String normalizeCode(String code) {

        if (code == null || code.isBlank()) {

            throw badRequest(
                    "Coupon code is required"
            );
        }

        return code.trim()
                .toUpperCase(Locale.ROOT);
    }

    // =====================================================
    // 12. CONVERT DATABASE VALUE TO BIGDECIMAL
    // =====================================================

    private BigDecimal optionalDecimal(
            Object value
    ) {

        if (value == null) {
            return null;
        }

        return new BigDecimal(
                value.toString()
        );
    }

    // =====================================================
    // 13. BAD REQUEST EXCEPTION
    // =====================================================

    private ResponseStatusException badRequest(
            String message
    ) {

        return new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                message
        );
    }

    // =====================================================
    // 14. NOT FOUND EXCEPTION
    // =====================================================

    private ResponseStatusException notFound() {

        return new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Coupon not found"
        );
    }
}
