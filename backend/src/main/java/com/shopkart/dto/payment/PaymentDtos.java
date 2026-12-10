package com.shopkart.dto.payment;

import jakarta.validation.constraints.*;

public final class PaymentDtos {

    private PaymentDtos() {}

    public record CreatePaymentRequest(

        @NotBlank
        @Pattern(regexp = "^[a-fA-F0-9-]{36}$")
        String checkoutId

    ) {}

    public record VerifyPaymentRequest(

        @NotBlank
        @Pattern(regexp = "^[a-fA-F0-9-]{36}$")
        String checkoutId,

        @NotBlank
        @Pattern(regexp = "^order_[A-Za-z0-9]+$")
        @Size(max = 100)
        String razorpayOrderId,

        @NotBlank
        @Pattern(regexp = "^pay_[A-Za-z0-9]+$")
        @Size(max = 100)
        String razorpayPaymentId,

        @NotBlank
        @Pattern(regexp = "^[a-fA-F0-9]{64}$")
        String razorpaySignature

    ) {}
}