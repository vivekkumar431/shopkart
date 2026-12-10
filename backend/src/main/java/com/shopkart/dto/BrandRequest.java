package com.shopkart.dto;

import jakarta.validation.constraints.*;

public record BrandRequest(

    @NotBlank
    @Size(max = 150)
    String name,

    @Size(max = 2000)
    String description,

    boolean active

) {}