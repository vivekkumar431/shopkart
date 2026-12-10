package com.shopkart.dto;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;

public record VariantRequest(

    @NotBlank
    @Size(max = 100)
    String sku,

    @NotBlank
    @Size(max = 50)
    String size,

    @NotBlank
    @Size(max = 50)
    String color,

    @NotNull
    @DecimalMin("0.01")
    @Digits(integer = 10, fraction = 2)
    BigDecimal mrp,

    @NotNull
    @DecimalMin("0.01")
    @Digits(integer = 10, fraction = 2)
    BigDecimal sellingPrice,

    @Min(0)
    @Max(1000000)
    int lowStockThreshold,

    boolean active

) {}