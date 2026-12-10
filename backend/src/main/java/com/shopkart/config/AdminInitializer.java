package com.shopkart.config;

import com.shopkart.entity.Role;
import com.shopkart.entity.User;
import com.shopkart.repository.RoleRepository;
import com.shopkart.repository.UserRepository;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;

@Component
public class AdminInitializer implements CommandLineRunner {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;

    @Value("${app.admin.email}")
    private String adminEmail;

    @Value("${app.admin.password}")
    private String adminPassword;

    public AdminInitializer(
        UserRepository userRepository,
        RoleRepository roleRepository,
        PasswordEncoder passwordEncoder
    ) {
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public void run(String... args) {

        if (adminEmail.isBlank() || adminPassword.isBlank()) {
            return;
        }

        String email = adminEmail.trim()
            .toLowerCase(Locale.ROOT);

        if (userRepository.existsByEmail(email)) {
            return;
        }

        if (adminPassword.length() < 12
            || adminPassword.getBytes(
                StandardCharsets.UTF_8
            ).length > 72) {

            throw new IllegalStateException(
                "Admin password must be at least 12 characters"
                + " and at most 72 UTF-8 bytes"
            );
        }

        Role adminRole = roleRepository
            .findByName("ROLE_ADMIN")
            .orElseThrow();

        User admin = new User();

        admin.setFullName("ShopKart Administrator");
        admin.setEmail(email);
        admin.setPassword(
            passwordEncoder.encode(adminPassword)
        );
        admin.setEnabled(true);
        admin.setEmailVerified(true);

        admin.setRoles(
            new HashSet<>(Set.of(adminRole))
        );

        userRepository.save(admin);
    }
}