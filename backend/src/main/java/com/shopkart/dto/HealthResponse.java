
package com.shopkart.dto;

public record HealthResponse(
    String application,
    String status,
    String database,
    String message
) {
}
