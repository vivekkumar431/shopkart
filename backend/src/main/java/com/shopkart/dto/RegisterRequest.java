package com.shopkart.dto;

import jakarta.validation.constraints.*;

public record RegisterRequest(

    @NotBlank(message = "Full name is required")
    @Size(min = 2, max = 100)
    String fullName,

    @NotBlank(message = "Email is required")
    @Email(message = "Enter a valid email")
    @Size(max = 150)
    String email,

    @NotBlank(message = "Password is required")
    @Size(min = 12, max = 72)
    String password,

    @Pattern(
        regexp = "^[+]?[0-9]{10,15}$",
        message = "Enter a valid phone number"
    )
    String phone

) {
}