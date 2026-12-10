package com.shopkart.dto;

import jakarta.validation.constraints.*;

public record EmailRequest(

    @NotBlank(message = "Email is required")
    @Email(message = "Invalid email address")
    @Size(max = 150)
    String email

) {}