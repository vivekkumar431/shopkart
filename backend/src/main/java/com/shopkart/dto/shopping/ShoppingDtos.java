package com.shopkart.dto.shopping;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;

import java.util.List;

public final class ShoppingDtos {

    private ShoppingDtos() {}

    public record CartRequest(

        @NotNull
        @Positive
        Long variantId,

        @Min(1)
        @Max(10)
        int quantity

    ) {}

    public record QuantityRequest(

        @Min(1)
        @Max(10)
        int quantity

    ) {}

    public record MergeRequest(

        @NotBlank
        @Pattern(
            regexp = "^[a-fA-F0-9-]{36}$"
        )
        String mergeId,

        @NotNull
        @Size(max = 100)
        List<@NotNull @Valid CartRequest> items

    ) {}

    public record AddressRequest(

        @NotBlank @Size(max = 100)
        String fullName,

        @NotBlank
        @Pattern(regexp = "^[6-9][0-9]{9}$")
        String phone,

        @NotBlank @Size(max = 255)
        String addressLine1,

        @Size(max = 255)
        String addressLine2,

        @NotBlank @Size(max = 100)
        String city,

        @NotBlank @Size(max = 100)
        String state,

        @NotBlank
        @Pattern(regexp = "^[1-9][0-9]{5}$")
        String postalCode,

        @NotBlank
        @Pattern(regexp = "HOME|WORK|OTHER")
        String addressType

    ) {}

    public record CheckoutRequest(

        @NotNull @Positive
        Long shippingAddressId,

        @NotNull @Positive
        Long billingAddressId,

        @Size(max = 50)
        String couponCode

    ) {}

    public record GuestCartRequest(

        @NotNull
        @Size(max = 100)
        List<@NotNull @Valid CartRequest> items

    ) {}
}