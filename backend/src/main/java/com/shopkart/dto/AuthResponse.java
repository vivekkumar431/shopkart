package com.shopkart.dto;

public record AuthResponse(
    String accessToken,
    String tokenType,
    UserResponse user
) {
}