package com.shopkart.dto.admin;

import jakarta.validation.constraints.*;
import java.util.List;

public record RolePermissionRequest(
        @NotNull @Size(max = 50) List<@NotBlank String> permissions) {
}
