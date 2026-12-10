package com.shopkart.controller;

import com.shopkart.dto.UserResponse;
import com.shopkart.repository.UserRepository;

import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/v1")
public class UserController {

    private final UserRepository userRepository;

    public UserController(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @GetMapping("/users/me")
    public UserResponse getCurrentUser(
        Authentication authentication
    ) {

        return userRepository
            .findByEmail(authentication.getName())
            .map(UserResponse::from)
            .orElseThrow();
    }

    @GetMapping("/admin/check")
    public Map<String, String> checkAdminAccess() {

        return Map.of(
            "message", "Admin authorization successful"
        );
    }
}