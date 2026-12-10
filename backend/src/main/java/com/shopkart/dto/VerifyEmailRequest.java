package com.shopkart.dto;

import jakarta.validation.constraints.*;

public record VerifyEmailRequest(

    @NotBlank
    @Pattern(regexp = "^[A-Za-z0-9_-]{43}$")
    String token

) {}