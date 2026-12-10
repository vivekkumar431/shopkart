package com.shopkart.dto.order;

import jakarta.validation.constraints.*;
import com.shopkart.enums.OrderStatus;

public final class OrderDtos {
    private OrderDtos() {
    }

    public record CancelRequest(
            @NotBlank @Size(max = 500) String reason) {
    }

    public record StatusRequest(
            @NotNull OrderStatus status,
            @Size(max = 500) String remarks) {
    }

    public record ShipmentRequest(
            @NotBlank @Size(max = 150) String courierName,
            @NotBlank @Size(max = 150) String trackingNumber,
            @Size(max = 1000) String trackingUrl) {
    }

    public record ReturnRequest(
            @Positive long orderItemId,
            @Positive int quantity,
            @NotBlank @Size(max = 500) String reason) {
    }

    public record ReturnDecision(
            @NotBlank @Pattern(regexp = "APPROVED|REJECTED") String status, @Size(max = 500) String remarks) {
    }

    public record ManualRefundRequest(
            @NotBlank @Size(max = 150) String payoutReference) {
    }
}
