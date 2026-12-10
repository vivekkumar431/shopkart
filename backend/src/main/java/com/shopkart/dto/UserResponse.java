package com.shopkart.dto;

import com.shopkart.entity.User;
import com.shopkart.entity.Role;

import java.util.List;

public record UserResponse(
    Long id,
    String fullName,
    String email,
    String phone,
    boolean emailVerified,
    List<String> roles
) {

    public static UserResponse from(User user) {

        return new UserResponse(
            user.getId(),
            user.getFullName(),
            user.getEmail(),
            user.getPhone(),
            user.isEmailVerified(),
            user.getRoles()
                .stream()
                .map(Role::getName)
                .sorted()
                .toList()
        );
    }
}