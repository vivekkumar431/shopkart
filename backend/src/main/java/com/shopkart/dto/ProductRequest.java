package com.shopkart.dto;

import jakarta.validation.constraints.*;

public record ProductRequest(

    @NotBlank
    @Size(max = 200)
    String name,

    @NotBlank
    @Size(max = 220)
    @Pattern(regexp = "^[a-z0-9]+(-[a-z0-9]+)*$")
    String slug,

    @NotBlank
    @Size(max = 20000)
    String description,

    @NotNull
    @Positive
    Long categoryId,

    @NotNull
    @Positive
    Long brandId,

    @NotBlank
    @Pattern(regexp = "DRAFT|ACTIVE|ARCHIVED")
    String status,

    boolean featured

) {}