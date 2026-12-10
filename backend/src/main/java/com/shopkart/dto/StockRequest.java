package com.shopkart.dto;

import jakarta.validation.constraints.*;

public record StockRequest(

    @NotBlank
    @Pattern(regexp = "IN|OUT")
    String type,

    @Min(1)
    @Max(1000000)
    int quantity,

    @NotBlank
    @Size(max = 255)
    String reason

) {}