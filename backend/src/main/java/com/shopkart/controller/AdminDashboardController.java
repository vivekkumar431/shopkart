
package com.shopkart.controller;

import com.shopkart.service.AdminDashboardService;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/v1/admin/dashboard")
public class AdminDashboardController {

    // =====================================================
    // 1. DEPENDENCY
    // =====================================================

    private final AdminDashboardService service;

    // =====================================================
    // 2. CONSTRUCTOR DEPENDENCY INJECTION
    // =====================================================

    public AdminDashboardController(
            AdminDashboardService service) {

        this.service = service;
    }

    // =====================================================
    // 3. ADMIN DASHBOARD API
    // =====================================================

    @GetMapping
    @PreAuthorize("""
            hasAnyRole('ADMIN', 'STAFF')
            and @permissionService.has(
                authentication, 'DASHBOARD_READ'
            )
            """)
    public Map<String, Object> dashboard(
            @RequestParam(defaultValue = "30") int days) {

        return service.dashboard(days);
    }
}
