
package com.shopkart.service;

import com.shopkart.repository.CatalogRepository;

import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@Service
public class PricingService {

    private final CatalogRepository repo;
    private final CouponService coupons;
    private final StoreSettingsService storeSettingsService;

    private static final BigDecimal ZERO =
            new BigDecimal("0.00");

    private static final BigDecimal HUNDRED =
            new BigDecimal("100");

    // =====================================================
    // 1. CONSTRUCTOR
    // =====================================================

    public PricingService(
            CatalogRepository repo,
            CouponService coupons,
            StoreSettingsService storeSettingsService
    ) {
        this.repo = repo;
        this.coupons = coupons;
        this.storeSettingsService = storeSettingsService;
    }

    // =====================================================
    // 2. ORDER LINE RECORD
    // =====================================================

    public record Line(
            long variantId,
            String productName,
            String sku,
            int quantity,
            BigDecimal unitPrice,
            BigDecimal discount,
            BigDecimal gstRate,
            BigDecimal gstAmount,
            BigDecimal lineTotal
    ) {}

    // =====================================================
    // 3. PRICING QUOTE RECORD
    // =====================================================

    public record Quote(
            List<Line> items,
            String couponCode,
            BigDecimal subtotal,
            BigDecimal discount,
            BigDecimal gstAmount,
            BigDecimal shippingCharge,
            BigDecimal totalAmount
    ) {}

    // =====================================================
    // 4. MONEY ROUNDING
    // =====================================================

    public static BigDecimal money(BigDecimal value) {

        return value.setScale(
                2,
                RoundingMode.HALF_UP
        );
    }

    // =====================================================
    // 5. CONVERT OBJECT TO BIGDECIMAL
    // =====================================================

    public static BigDecimal decimal(Object value) {

        if (value == null) {

            throw ShoppingService.bad(
                    "Product pricing or GST is not configured"
            );
        }

        try {

            return new BigDecimal(value.toString());

        } catch (NumberFormatException error) {

            throw ShoppingService.bad(
                    "Invalid pricing value"
            );
        }
    }

    // =====================================================
    // 6. CALCULATE INCLUDED GST
    // =====================================================

    public BigDecimal includedGst(
            BigDecimal amount,
            BigDecimal rate
    ) {

        if (amount == null
                || amount.signum() < 0
                || rate == null
                || rate.signum() < 0) {

            throw ShoppingService.bad(
                    "Invalid amount or GST rate"
            );
        }

        return amount.multiply(rate)
                .divide(
                        HUNDRED.add(rate),
                        2,
                        RoundingMode.HALF_UP
                );
    }

    // =====================================================
    // 7. NORMALIZE COUPON CODE
    // =====================================================

    private String normalizeCoupon(String code) {

        if (code == null || code.isBlank()) {
            return "";
        }

        return code.trim()
                .toUpperCase(Locale.ROOT);
    }

    // =====================================================
    // 8. CALCULATE COUPON DISCOUNT
    // =====================================================

    private BigDecimal discount(
            String code,
            BigDecimal subtotal
    ) {

        String normalizedCode =
                normalizeCoupon(code);

        // No coupon applied

        if (normalizedCode.isEmpty()) {
            return ZERO;
        }

        // Validate subtotal

        if (subtotal == null
                || subtotal.signum() <= 0) {

            throw ShoppingService.bad(
                    "Invalid subtotal for coupon"
            );
        }

        // Centralized coupon validation

        BigDecimal result = coupons.calculateDiscount(
                normalizedCode,
                subtotal
        );

        if (result == null
                || result.signum() <= 0
                || result.compareTo(subtotal) > 0) {

            throw ShoppingService.bad(
                    "Coupon is not applicable to this order"
            );
        }

        return money(result);
    }

    // =====================================================
    // 9. CALCULATE COMPLETE ORDER PRICING
    // =====================================================

    public Quote calculate(
            List<Map<String, Object>> rows,
            String couponCode
    ) {

        // -------------------------------------------------
        // 9.1 Validate cart
        // -------------------------------------------------

        if (rows == null || rows.isEmpty()) {

            throw ShoppingService.bad(
                    "Cart is empty"
            );
        }

        // -------------------------------------------------
        // 9.2 Calculate order subtotal
        // -------------------------------------------------

        BigDecimal subtotal = ZERO;

        for (var row : rows) {

            BigDecimal unitPrice = decimal(
                    row.get("unit_price")
            );

            BigDecimal quantity = decimal(
                    row.get("quantity")
            );

            if (unitPrice.signum() < 0
                    || quantity.signum() <= 0
                    || quantity.stripTrailingZeros().scale() > 0) {

                throw ShoppingService.bad(
                        "Invalid product price or quantity"
                );
            }

            BigDecimal gross = money(
                    unitPrice.multiply(quantity)
            );

            subtotal = subtotal.add(gross);
        }

        subtotal = money(subtotal);

        // -------------------------------------------------
        // 9.3 Normalize coupon code
        // -------------------------------------------------

        String normalizedCoupon =
                normalizeCoupon(couponCode);

        // -------------------------------------------------
        // 9.4 Calculate coupon discount
        // -------------------------------------------------

        BigDecimal discount = discount(
                normalizedCoupon,
                subtotal
        );

        BigDecimal remainingDiscount = discount;
        BigDecimal remainingGross = subtotal;
        BigDecimal gst = ZERO;

        List<Line> lines = new ArrayList<>();

        // -------------------------------------------------
        // 9.5 Calculate product-wise pricing
        // -------------------------------------------------

        for (var row : rows) {

            BigDecimal unitPrice = decimal(
                    row.get("unit_price")
            );

            int quantity;

            try {

                quantity = decimal(
                        row.get("quantity")
                ).intValueExact();

            } catch (ArithmeticException error) {

                throw ShoppingService.bad(
                        "Invalid product quantity"
                );
            }

            BigDecimal gross = money(
                    unitPrice.multiply(
                            BigDecimal.valueOf(quantity)
                    )
            );

            // ---------------------------------------------
            // Allocate coupon discount proportionally
            // ---------------------------------------------

            BigDecimal allocated =
                    remainingGross.signum() == 0

                    ? ZERO

                    : money(
                            remainingDiscount
                                    .multiply(gross)
                                    .divide(
                                            remainingGross,
                                            8,
                                            RoundingMode.HALF_UP
                                    )
                    )
                    .min(gross)
                    .min(remainingDiscount);

            remainingDiscount =
                    remainingDiscount.subtract(allocated);

            remainingGross =
                    remainingGross.subtract(gross);

            // ---------------------------------------------
            // Calculate discounted product amount
            // ---------------------------------------------

            BigDecimal net = money(
                    gross.subtract(allocated)
            );

            // ---------------------------------------------
            // Calculate product GST
            // ---------------------------------------------

            BigDecimal rate = decimal(
                    row.get("gst_rate")
            );

            BigDecimal lineGst = includedGst(
                    net,
                    rate
            );

            gst = gst.add(lineGst);

            // ---------------------------------------------
            // Create product pricing snapshot
            // ---------------------------------------------

            lines.add(
                    new Line(
                            ShoppingService.number(
                                    row,
                                    "variant_id"
                            ),
                            row.get("product_name").toString(),
                            row.get("sku").toString(),
                            quantity,
                            unitPrice,
                            allocated,
                            rate,
                            lineGst,
                            net
                    )
            );
        }

        // -------------------------------------------------
        // 9.6 Verify discount allocation consistency
        // -------------------------------------------------

        if (remainingDiscount.signum() != 0
                || remainingGross.signum() != 0) {

            throw new IllegalStateException(
                    "Order pricing allocation mismatch"
            );
        }

        // -------------------------------------------------
        // 9.7 Calculate discounted subtotal
        // -------------------------------------------------

        BigDecimal discountedSubtotal = money(
                subtotal.subtract(discount)
        );

        // -------------------------------------------------
        // 9.8 STEP 37: DYNAMIC SHIPPING INTEGRATION
        // -------------------------------------------------

        BigDecimal shipping =
                storeSettingsService.shippingCharge(
                        discountedSubtotal
                );

        // -------------------------------------------------
        // 9.9 Calculate final payable amount
        // -------------------------------------------------

        // Product prices are GST-inclusive.
        // GST must not be added again.

        BigDecimal totalAmount = money(
                discountedSubtotal.add(shipping)
        );

        // -------------------------------------------------
        // 9.10 Return complete pricing quote
        // -------------------------------------------------

        return new Quote(
                List.copyOf(lines),
                normalizedCoupon,
                subtotal,
                discount,
                money(gst),
                shipping,
                totalAmount
        );
    }
}
