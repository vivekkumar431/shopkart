
package com.shopkart.config;

import com.shopkart.security.CustomUserDetailsService;
import com.shopkart.security.JwtAuthenticationFilter;
import com.shopkart.security.AdminAuditFilter;
import com.shopkart.service.AuditService;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;

import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class SecurityConfig {

        private final JwtAuthenticationFilter jwtFilter;

        private final CustomUserDetailsService userDetailsService;

        private final AuditService auditService;

        // =====================================================
        // 1. CONSTRUCTOR DEPENDENCY INJECTION
        // =====================================================

        public SecurityConfig(
                        JwtAuthenticationFilter jwtFilter,
                        CustomUserDetailsService userDetailsService,
                        AuditService auditService) {

                this.jwtFilter = jwtFilter;
                this.userDetailsService = userDetailsService;
                this.auditService = auditService;
        }

        // =====================================================
        // 2. PASSWORD ENCODER
        // =====================================================

        @Bean
        public PasswordEncoder passwordEncoder() {

                return new BCryptPasswordEncoder(12);
        }

        // =====================================================
        // 3. AUTHENTICATION PROVIDER
        // =====================================================

        @Bean
        public DaoAuthenticationProvider authenticationProvider() {

                DaoAuthenticationProvider provider = new DaoAuthenticationProvider(userDetailsService);

                provider.setPasswordEncoder(passwordEncoder());

                return provider;
        }

        // =====================================================
        // 4. AUTHENTICATION MANAGER
        // =====================================================

        @Bean
        public AuthenticationManager authenticationManager(
                        AuthenticationConfiguration configuration)
                        throws Exception {

                return configuration.getAuthenticationManager();
        }

        // =====================================================
        // 5. SECURITY FILTER CHAIN
        // =====================================================

        @Bean
        public SecurityFilterChain securityFilterChain(
                        HttpSecurity http) throws Exception {

                http

                                // CORS configuration

                                .cors(cors -> {
                                })

                                // Disable default authentication mechanisms

                                .csrf(AbstractHttpConfigurer::disable)

                                .formLogin(AbstractHttpConfigurer::disable)

                                .httpBasic(AbstractHttpConfigurer::disable)

                                // Stateless JWT authentication

                                .sessionManagement(session -> session.sessionCreationPolicy(
                                                SessionCreationPolicy.STATELESS))

                                // =================================================
                                // 6. API AUTHORIZATION
                                // =================================================

                                .authorizeHttpRequests(auth -> auth

                                                // Allow CORS preflight requests

                                                .requestMatchers(
                                                                HttpMethod.OPTIONS,
                                                                "/**")
                                                .permitAll()

                                                // Public authentication APIs

                                                .requestMatchers(
                                                                HttpMethod.POST,

                                                                "/api/v1/auth/register",
                                                                "/api/v1/auth/login",
                                                                "/api/v1/auth/admin/login",
                                                                "/api/v1/auth/refresh",
                                                                "/api/v1/auth/logout",

                                                                "/api/v1/auth/verify-email",
                                                                "/api/v1/auth/resend-verification",
                                                                "/api/v1/auth/forgot-password",
                                                                "/api/v1/auth/reset-password"

                                                ).permitAll()

                                                // Public storefront APIs

                                                .requestMatchers(
                                                                HttpMethod.GET,

                                                                "/api/v1/health",

                                                                "/api/v1/products",
                                                                "/api/v1/products/**",

                                                                "/api/v1/categories",
                                                                "/api/v1/categories/**",

                                                                "/api/v1/brands",

                                                                "/actuator/health"

                                                ).permitAll()

                                                // Swagger API documentation

                                                .requestMatchers(
                                                                "/swagger-ui/**",
                                                                "/swagger-ui.html",
                                                                "/v3/api-docs/**")
                                                .permitAll()

                                                // Guest cart price calculation

                                                .requestMatchers(
                                                                HttpMethod.POST,
                                                                "/api/v1/cart/guest/quote")
                                                .permitAll()

                                                // Razorpay webhook
                                                // Signature verification is handled
                                                // inside the webhook controller.

                                                .requestMatchers(
                                                                HttpMethod.POST,
                                                                "/api/v1/webhooks/razorpay")
                                                .permitAll()

                                                // Admin APIs
                                                // Keep ADMIN-only until every admin endpoint
                                                // has been secured and tested for staff access.

                                                .requestMatchers(
                                                                HttpMethod.GET,
                                                                "/api/v1/admin/me/permissions")
                                                .hasAnyRole("ADMIN", "STAFF")

                                                .requestMatchers("/api/v1/admin/**")
                                                .hasRole("ADMIN")

                                                .requestMatchers(
                                                                HttpMethod.GET,
                                                                "/api/v1/content/**")
                                                .permitAll()
                                                .requestMatchers(
                                                                "/api/v1/admin/**")
                                                .hasAnyRole("ADMIN", "STAFF")
                                                .requestMatchers(
                                                                "/api/v1/notifications/**",
                                                                "/api/v1/support/**")
                                                .authenticated()

                                                // Customer protected APIs

                                                .requestMatchers(
                                                                "/api/v1/cart/**",
                                                                "/api/v1/wishlist/**",
                                                                "/api/v1/addresses/**",
                                                                "/api/v1/checkout/**",
                                                                "/api/v1/payments/**",
                                                                "/api/v1/orders/**")
                                                .hasRole("CUSTOMER")

                                                // All remaining APIs require authentication

                                                .anyRequest().authenticated()

                                )

                                // =================================================
                                // 7. EXCEPTION HANDLING
                                // =================================================

                                .exceptionHandling(errors -> errors

                                                // HTTP 401 - Authentication required

                                                .authenticationEntryPoint(
                                                                (request, response, exception) -> {

                                                                        response.setStatus(401);

                                                                        response.setContentType(
                                                                                        "application/json");

                                                                        response.getWriter().write(
                                                                                        "{\"message\":\"Authentication required\"}");
                                                                })

                                                // HTTP 403 - Access denied

                                                .accessDeniedHandler(
                                                                (request, response, exception) -> {

                                                                        response.setStatus(403);

                                                                        response.setContentType(
                                                                                        "application/json");

                                                                        response.getWriter().write(
                                                                                        "{\"message\":\"Access denied\"}");
                                                                })

                                )

                                // =================================================
                                // 8. REGISTER AUTHENTICATION PROVIDER
                                // =================================================

                                .authenticationProvider(
                                                authenticationProvider())

                                // =================================================
                                // 9. REGISTER JWT AUTHENTICATION FILTER
                                // =================================================

                                .addFilterBefore(
                                                jwtFilter,
                                                UsernamePasswordAuthenticationFilter.class);

                // =====================================================
                // 10. REGISTER ADMIN AUDIT FILTER
                // =====================================================

                http.addFilterAfter(
                                new AdminAuditFilter(auditService),
                                JwtAuthenticationFilter.class);

                // =====================================================
                // 11. BUILD SECURITY FILTER CHAIN
                // =====================================================

                return http.build();
        }
}
