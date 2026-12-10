package com.shopkart.dto.admin;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

public record CouponRequest(
        @NotBlank @Pattern(regexp = "^[A-Za-z0-9_-]{3,50}$") String code,
        @NotBlank @Pattern(regexp = "PERCENTAGE|FIXED") String discountType,
        @NotNull @DecimalMin("0.01") @Digits(integer = 10, fraction = 2) BigDecimal discountValue,
        @NotNull @DecimalMin("0.00") @Digits(integer = 10, fraction = 2) BigDecimal minimumOrderAmount,
        @DecimalMin("0.01") @Digits(integer = 10, fraction = 2) BigDecimal maximumDiscount,
        @Min(1) int usageLimit,
        @NotNull LocalDateTime startsAt,
        @NotNull LocalDateTime expiresAt,
        boolean active) {
}