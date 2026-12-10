package com.shopkart.controller;

import com.shopkart.dto.*;
import com.shopkart.service.AccountSecurityService;
import com.shopkart.service.RateLimitService;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.time.Duration;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/auth")
public class AccountSecurityController {

    private final AccountSecurityService securityService;
    private final RateLimitService rateLimitService;

    @Value("${app.frontend-url}")
    private String frontendUrl;

    @Value("${app.cookie.secure}")
    private boolean secureCookie;

    public AccountSecurityController(
            AccountSecurityService securityService,
            RateLimitService rateLimitService) {
        this.securityService = securityService;
        this.rateLimitService = rateLimitService;
    }

    @PostMapping("/verify-email")
    public Map<String, String> verifyEmail(
            @Valid @RequestBody VerifyEmailRequest body,
            HttpServletRequest request) {

        validateOrigin(request);

        rateLimitService.check(
                "verify-email",
                request.getRemoteAddr(),
                "",
                10,
                Duration.ofMinutes(1));

        securityService.verifyEmail(body.token());

        return Map.of(
                "message", "Email verified successfully");
    }

    @PostMapping("/resend-verification")
    public Map<String, String> resendVerification(
            @Valid @RequestBody EmailRequest body,
            HttpServletRequest request) {

        validateOrigin(request);

        rateLimitService.check(
                "resend-verification",
                request.getRemoteAddr(),
                body.email(),
                3,
                Duration.ofMinutes(15));

        securityService.sendVerification(body.email());

        return Map.of(
                "message",
                "If eligible, a verification email will be sent");
    }

    @PostMapping("/forgot-password")
    public Map<String, String> forgotPassword(
            @Valid @RequestBody EmailRequest body,
            HttpServletRequest request) {

        validateOrigin(request);

        rateLimitService.check(
                "forgot-password",
                request.getRemoteAddr(),
                body.email(),
                3,
                Duration.ofMinutes(15));

        securityService.forgotPassword(body.email());

        return Map.of(
                "message",
                "If an eligible account exists, a reset link will be sent");
    }

    @PostMapping("/reset-password")
    public ResponseEntity<Map<String, String>> resetPassword(
            @Valid @RequestBody ResetPasswordRequest body,
            HttpServletRequest request) {

        validateOrigin(request);

        rateLimitService.check(
                "reset-password",
                request.getRemoteAddr(),
                "",
                10,
                Duration.ofMinutes(1));

        securityService.resetPassword(
                body.token(),
                body.newPassword());

        return passwordChangedResponse();
    }

    @PostMapping("/change-password")
    public ResponseEntity<Map<String, String>> changePassword(
            @Valid @RequestBody ChangePasswordRequest body,
            Authentication authentication,
            HttpServletRequest request) {

        validateOrigin(request);

        rateLimitService.check(
                "change-password",
                request.getRemoteAddr(),
                authentication.getName(),
                5,
                Duration.ofMinutes(15));

        securityService.changePassword(
                authentication.getName(),
                body.currentPassword(),
                body.newPassword());

        return passwordChangedResponse();
    }

    private ResponseEntity<Map<String, String>> passwordChangedResponse() {

        ResponseCookie cookie = ResponseCookie
                .from("shopkart_refresh", "")
                .httpOnly(true)
                .secure(secureCookie)
                .sameSite("Strict")
                .path("/api/v1/auth")
                .maxAge(Duration.ZERO)
                .build();

        return ResponseEntity.ok()
                .header(
                        HttpHeaders.SET_COOKIE,
                        cookie.toString())
                .body(Map.of(
                        "message",
                        "Password updated. Please login again."));
    }

    private void validateOrigin(
            HttpServletRequest request) {

        if (!frontendUrl.equals(request.getHeader("Origin"))
                || !"1".equals(
                        request.getHeader("X-ShopKart-Request"))) {

            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Invalid request origin");
        }
    }
}