package com.shopkart.dto;

import jakarta.validation.constraints.*;

public record SupportReplyRequest(
        @NotBlank 
        @Size(max = 5000)
        String message) {
}
