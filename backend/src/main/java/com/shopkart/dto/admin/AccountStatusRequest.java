package com.shopkart.dto.admin;

import jakarta.validation.constraints.NotNull;

public record AccountStatusRequest(
        @NotNull Boolean enabled) {
}
