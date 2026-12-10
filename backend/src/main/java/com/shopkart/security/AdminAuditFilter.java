
package com.shopkart.security;

import com.shopkart.service.AuditService;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Set;

public class AdminAuditFilter extends OncePerRequestFilter {

    // =====================================================
    // 1. LOGGER
    // =====================================================

    private static final Logger log =
            LoggerFactory.getLogger(AdminAuditFilter.class);


    // =====================================================
    // 2. DEPENDENCY
    // =====================================================

    private final AuditService auditService;


    // =====================================================
    // 3. CONSTRUCTOR
    // =====================================================

    public AdminAuditFilter(AuditService auditService) {

        this.auditService = auditService;
    }


    // =====================================================
    // 4. AUDITABLE HTTP METHODS
    // =====================================================

    private static final Set<String> AUDIT_METHODS =
            Set.of("POST", "PUT", "PATCH", "DELETE");


    // =====================================================
    // 5. AUDIT FILTER
    // =====================================================

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain chain)
            throws ServletException, IOException {

        // Continue processing the request

        chain.doFilter(request, response);

        String path = request.getRequestURI();

        String method = request.getMethod();


        // Audit only admin API requests

        if (!path.startsWith("/api/v1/admin/")) {
            return;
        }


        // Audit only modification requests

        if (!AUDIT_METHODS.contains(method)) {
            return;
        }


        // Get authenticated user

        Authentication auth = SecurityContextHolder
                .getContext()
                .getAuthentication();


        // Ignore unauthenticated and anonymous users

        if (auth == null
                || !auth.isAuthenticated()
                || auth instanceof AnonymousAuthenticationToken) {

            return;
        }


        // Save admin activity

        try {

            auditService.record(
                    auth.getName(),
                    method,
                    "ADMIN_API",
                    path + " HTTP " + response.getStatus(),
                    request.getRemoteAddr()
            );

        } catch (RuntimeException ex) {

            log.error(
                    "Unable to persist admin audit event",
                    ex
            );
        }
    }
}
