package com.shopkart.dto.admin;

import jakarta.validation.constraints.*;

public record StaffRequest(
        @NotBlank @Size(max = 150) String fullName,
        @NotBlank @Email @Size(max = 255) String email,
        @NotBlank @Size(min = 12, max = 72) String password,
        @Size(max = 20) String phone) {
}
