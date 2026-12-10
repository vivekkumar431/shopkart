package com.shopkart.dto;

import jakarta.validation.constraints.*;

public record SupportTicketRequest(
        @Positive Long orderId,
        @NotBlank @Size(max = 200) String subject,
        @NotBlank @Pattern(regexp = "ORDER|PAYMENT|REFUND|DELIVERY|OTHER") String category,
        @NotBlank @Size(max = 5000) String message) {
}