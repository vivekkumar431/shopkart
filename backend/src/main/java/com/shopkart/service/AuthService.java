package com.shopkart.service;

import com.shopkart.dto.*;
import com.shopkart.entity.*;
import com.shopkart.repository.*;
import com.shopkart.security.*;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.Base64;
import java.util.HashSet;
import java.util.HexFormat;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import com.shopkart.util.TokenUtils;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;
    private final CustomUserDetailsService userDetailsService;

    private final SecureRandom secureRandom = new SecureRandom();

    @Value("${app.jwt.refresh-expiration}")
    private long refreshExpiration;

    public AuthService(
            UserRepository userRepository,
            RoleRepository roleRepository,
            RefreshTokenRepository refreshTokenRepository,
            PasswordEncoder passwordEncoder,
            AuthenticationManager authenticationManager,
            JwtService jwtService,
            CustomUserDetailsService userDetailsService) {
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.refreshTokenRepository = refreshTokenRepository;
        this.passwordEncoder = passwordEncoder;
        this.authenticationManager = authenticationManager;
        this.jwtService = jwtService;
        this.userDetailsService = userDetailsService;
    }

    public record LoginResult(
            AuthResponse response,
            String refreshToken) {
    }

    @Transactional
    public UserResponse register(RegisterRequest request) {

        String email = normalizeEmail(request.email());

        if (userRepository.existsByEmail(email)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Unable to register with this email");
        }

        validatePassword(request.password());

        Role role = roleRepository.findByName("ROLE_CUSTOMER")
                .orElseThrow();

        User user = new User();

        user.setFullName(request.fullName().trim());
        user.setEmail(email);
        user.setPassword(
                passwordEncoder.encode(request.password()));
        user.setPhone(request.phone());
        user.setEnabled(true);
        user.setEmailVerified(false);

        user.setRoles(new HashSet<>(Set.of(role)));

        return UserResponse.from(userRepository.save(user));
    }

    @Transactional
    public LoginResult login(
            LoginRequest request,
            boolean adminOnly) {

        String email = normalizeEmail(request.email());

        validatePassword(request.password());

        authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(
                        email,
                        request.password()));

        User user = userRepository.findByEmail(email)
                .orElseThrow();

        if (adminOnly && user.getRoles().stream()
                .noneMatch(role -> role.getName().equals("ROLE_ADMIN"))) {

            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Admin access required");
        }

        return issueTokens(user);
    }

    @Transactional(noRollbackFor = ResponseStatusException.class)
    public LoginResult refresh(String rawToken) {

        if (rawToken == null || rawToken.isBlank()) {
            throw unauthorized();
        }

        String hash = TokenUtils.hashToken(rawToken);

        RefreshToken found = refreshTokenRepository
                .findByTokenHash(hash)
                .orElseThrow(this::unauthorized);

        User user = userRepository
                .findByIdForUpdate(found.getUser().getId())
                .orElseThrow(this::unauthorized);

        RefreshToken token = refreshTokenRepository
                .findForUpdate(hash)
                .orElseThrow(this::unauthorized);

        if (token.isRevoked()) {

            refreshTokenRepository.revokeFamily(
                    token.getFamilyId());

            user.incrementTokenVersion();

            userRepository.save(user);

            throw unauthorized();
        }

        if (!token.getExpiresAt().isAfter(Instant.now())
                || !user.isEnabled()
                || !user.isEmailVerified()) {

            throw unauthorized();
        }

        token.setRevoked(true);

        refreshTokenRepository.saveAndFlush(token);

        return issueTokens(
                user,
                token.getFamilyId());
    }

    @Transactional
    public void logout(String rawToken) {

        if (rawToken == null || rawToken.isBlank()) {
            return;
        }

        refreshTokenRepository
                .findForUpdate(
                        TokenUtils.hashToken(rawToken))
                .ifPresent(token -> {

                    refreshTokenRepository.revokeFamily(
                            token.getFamilyId());
                });
    }

    private LoginResult issueTokens(User user) {

        return issueTokens(
                user,
                UUID.randomUUID().toString());
    }

    private LoginResult issueTokens(
            User user,
            String familyId) {

        String accessToken = jwtService.generateToken(
                userDetailsService.loadUserByUsername(
                        user.getEmail()));

        String rawToken = TokenUtils.generateToken();

        RefreshToken refreshToken = new RefreshToken();

        refreshToken.setUser(user);

        refreshToken.setTokenHash(
                TokenUtils.hashToken(rawToken));

        refreshToken.setFamilyId(familyId);

        refreshToken.setExpiresAt(
                Instant.now().plusMillis(refreshExpiration));

        refreshToken.setRevoked(false);

        refreshTokenRepository.save(refreshToken);

        return new LoginResult(
                new AuthResponse(
                        accessToken,
                        "Bearer",
                        UserResponse.from(user)),
                rawToken);
    }

    private String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }

    private void validatePassword(String password) {

        if (password.getBytes(StandardCharsets.UTF_8).length > 72) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Password must not exceed 72 UTF-8 bytes");
        }
    }

    private String hash(String token) {

        try {

            byte[] digest = MessageDigest
                    .getInstance("SHA-256")
                    .digest(token.getBytes(StandardCharsets.UTF_8));

            return HexFormat.of().formatHex(digest);

        } catch (NoSuchAlgorithmException exception) {

            throw new IllegalStateException(
                    "SHA-256 unavailable",
                    exception);
        }
    }

    private ResponseStatusException unauthorized() {

        return new ResponseStatusException(
                HttpStatus.UNAUTHORIZED,
                "Invalid or expired session");
    }
}