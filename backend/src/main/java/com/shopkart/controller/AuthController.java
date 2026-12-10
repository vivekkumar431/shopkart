package com.shopkart.controller;

import com.shopkart.dto.*;
import com.shopkart.service.AuthService;
import com.shopkart.service.AccountSecurityService;
import com.shopkart.service.RateLimitService;

import jakarta.validation.Valid;
import jakarta.servlet.http.HttpServletRequest;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.time.Duration;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {

        private static final String COOKIE_NAME = "shopkart_refresh";

        private final AuthService authService;

        private final AccountSecurityService accountSecurityService;

        private final RateLimitService rateLimitService;

        public AuthController(
                        AuthService authService,
                        AccountSecurityService accountSecurityService,
                        RateLimitService rateLimitService) {
                this.authService = authService;
                this.accountSecurityService = accountSecurityService;
                this.rateLimitService = rateLimitService;
        }

        @Value("${app.frontend-url}")
        private String frontendUrl;

        @Value("${app.cookie.secure}")
        private boolean secureCookie;

        @Value("${app.jwt.refresh-expiration}")
        private long refreshExpiration;

        @PostMapping("/register")
        public ResponseEntity<UserResponse> register(
                        @Valid @RequestBody RegisterRequest request,
                        HttpServletRequest httpRequest) {

                validateBrowserRequest(httpRequest);

                rateLimitService.check(
                                "register",
                                httpRequest.getRemoteAddr(),
                                request.email(),
                                3,
                                Duration.ofMinutes(15));

                UserResponse user = authService.register(request);

                accountSecurityService.sendVerification(
                                user.email());

                return ResponseEntity
                                .status(HttpStatus.CREATED)
                                .body(user);
        }

        @PostMapping("/login")
        public ResponseEntity<AuthResponse> login(
                        @Valid @RequestBody LoginRequest request,
                        HttpServletRequest httpRequest) {

                validateBrowserRequest(httpRequest);

                rateLimitService.check(
                                "login",
                                httpRequest.getRemoteAddr(),
                                request.email(),
                                5,
                                Duration.ofMinutes(1));

                return loginResponse(
                                authService.login(request, false));
        }

        @PostMapping("/admin/login")
        public ResponseEntity<AuthResponse> adminLogin(
                        @Valid @RequestBody LoginRequest request,
                        HttpServletRequest httpRequest) {

                validateBrowserRequest(httpRequest);

                rateLimitService.check(
                                "login",
                                httpRequest.getRemoteAddr(),
                                request.email(),
                                5,
                                Duration.ofMinutes(1));

                return loginResponse(
                                authService.login(request, true));
        }

        @PostMapping("/refresh")
        public ResponseEntity<AuthResponse> refresh(
                        @CookieValue(name = COOKIE_NAME, required = false) String token,
                        HttpServletRequest request) {

                validateBrowserRequest(request);

                return loginResponse(authService.refresh(token));
        }

        @PostMapping("/logout")
        public ResponseEntity<Void> logout(
                        @CookieValue(name = COOKIE_NAME, required = false) String token,
                        HttpServletRequest request) {

                validateBrowserRequest(request);

                authService.logout(token);

                return ResponseEntity.noContent()
                                .header(
                                                HttpHeaders.SET_COOKIE,
                                                createCookie("", Duration.ZERO).toString())
                                .build();
        }

        private ResponseEntity<AuthResponse> loginResponse(
                        AuthService.LoginResult result) {

                ResponseCookie cookie = createCookie(
                                result.refreshToken(),
                                Duration.ofMillis(refreshExpiration));

                return ResponseEntity.ok()
                                .header(HttpHeaders.SET_COOKIE, cookie.toString())
                                .cacheControl(CacheControl.noStore())
                                .body(result.response());
        }

        private ResponseCookie createCookie(
                        String token,
                        Duration maxAge) {

                return ResponseCookie.from(COOKIE_NAME, token)
                                .httpOnly(true)
                                .secure(secureCookie)
                                .sameSite("Strict")
                                .path("/api/v1/auth")
                                .maxAge(maxAge)
                                .build();
        }

        private void validateBrowserRequest(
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