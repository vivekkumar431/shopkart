package com.shopkart.dto;

import jakarta.validation.constraints.*;

public record CategoryRequest(

    @NotBlank
    @Size(max = 150)
    String name,

    @NotBlank
    @Size(max = 180)
    @Pattern(regexp = "^[a-z0-9]+(-[a-z0-9]+)*$")
    String slug,

    @Size(max = 2000)
    String description,

    @Positive
    Long parentId,

    boolean active

) {}