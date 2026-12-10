
package com.shopkart.controller;

import com.shopkart.dto.admin.AccountStatusRequest;
import com.shopkart.dto.admin.RolePermissionRequest;
import com.shopkart.dto.admin.StaffRequest;

import com.shopkart.security.PermissionService;
import com.shopkart.service.AdminManagementService;

import jakarta.validation.Valid;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/admin")
@PreAuthorize("hasAnyRole('ADMIN', 'STAFF')")
public class AdminManagementController {

    // =====================================================
    // 1. DEPENDENCIES
    // =====================================================

    private final AdminManagementService service;
    private final PermissionService permissionService;


    // =====================================================
    // 2. CONSTRUCTOR DEPENDENCY INJECTION
    // =====================================================

    public AdminManagementController(
            AdminManagementService service,
            PermissionService permissionService) {

        this.service = service;
        this.permissionService = permissionService;
    }


    // =====================================================
    // 3. CURRENT USER PERMISSIONS
    // =====================================================

    @GetMapping("/me/permissions")
    @PreAuthorize("hasAnyRole('ADMIN', 'STAFF')")
    public List<String> myPermissions(
            Authentication authentication) {

        return permissionService.permissions(
                authentication.getName()
        );
    }


    // =====================================================
    // 4. CUSTOMER MANAGEMENT
    // =====================================================

    // Get all customers with search and pagination

    @GetMapping("/customers")
    @PreAuthorize("""
            hasAnyRole('ADMIN', 'STAFF') and
            @permissionService.has(
                authentication, 'CUSTOMER_READ'
            )
            """)
    public Object customers(
            @RequestParam(defaultValue = "") String search,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {

        return service.accounts(
                "ROLE_CUSTOMER",
                search,
                page,
                size
        );
    }


    // Get customer details

    @GetMapping("/customers/{id}")
    @PreAuthorize("""
            hasAnyRole('ADMIN', 'STAFF') and
            @permissionService.has(
                authentication, 'CUSTOMER_READ'
            )
            """)
    public Object customer(@PathVariable long id) {

        return service.customerDetails(id);
    }


    // Enable or disable customer account

    @PatchMapping("/customers/{id}/status")
    @PreAuthorize("""
            hasAnyRole('ADMIN', 'STAFF') and
            @permissionService.has(
                authentication, 'CUSTOMER_MANAGE'
            )
            """)
    public Object customerStatus(
            @PathVariable long id,
            @Valid @RequestBody AccountStatusRequest request) {

        service.updateStatus(
                id,
                "ROLE_CUSTOMER",
                request.enabled()
        );

        return Map.of(
                "message", "Customer updated"
        );
    }


    // =====================================================
    // 5. STAFF MANAGEMENT
    // =====================================================

    // Get all staff accounts

    @GetMapping("/staff")
    @PreAuthorize("hasRole('ADMIN')")
    public Object staff(
            @RequestParam(defaultValue = "") String search,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {

        return service.accounts(
                "ROLE_STAFF",
                search,
                page,
                size
        );
    }


    // Create new staff account

    @PostMapping("/staff")
    @PreAuthorize("hasRole('ADMIN')")
    public Object createStaff(
            @Valid @RequestBody StaffRequest request) {

        service.createStaff(request);

        return Map.of(
                "message", "Staff account created"
        );
    }


    // Enable or disable staff account

    @PatchMapping("/staff/{id}/status")
    @PreAuthorize("hasRole('ADMIN')")
    public Object staffStatus(
            @PathVariable long id,
            @Valid @RequestBody AccountStatusRequest request) {

        service.updateStatus(
                id,
                "ROLE_STAFF",
                request.enabled()
        );

        return Map.of(
                "message", "Staff updated"
        );
    }


    // =====================================================
    // 6. ROLE MANAGEMENT
    // =====================================================

    // Get all application roles

    @GetMapping("/roles")
    @PreAuthorize("hasRole('ADMIN')")
    public Object roles() {

        return service.roles();
    }


    // =====================================================
    // 7. PERMISSION MANAGEMENT
    // =====================================================

    // Get all available permissions

    @GetMapping("/permissions")
    @PreAuthorize("hasRole('ADMIN')")
    public Object permissions() {

        return service.allPermissions();
    }


    // Get assigned staff permissions

    @GetMapping("/roles/staff/permissions")
    @PreAuthorize("hasRole('ADMIN')")
    public Object staffPermissions() {

        return service.rolePermissions(
                "ROLE_STAFF"
        );
    }


    // Update staff permissions

    @PutMapping("/roles/staff/permissions")
    @PreAuthorize("hasRole('ADMIN')")
    public Object updatePermissions(
            @Valid @RequestBody RolePermissionRequest request) {

        service.updateStaffPermissions(
                request.permissions()
        );

        return Map.of(
                "message", "Permissions updated"
        );
    }


    // =====================================================
    // 8. STORE SETTINGS
    // =====================================================

    // Get store settings

    @GetMapping("/settings")
    @PreAuthorize("""
            hasAnyRole('ADMIN', 'STAFF') and
            @permissionService.has(
                authentication, 'SETTINGS_READ'
            )
            """)
    public Object settings() {

        return service.settings();
    }


    // Update store settings

    @PutMapping("/settings")
    @PreAuthorize("""
            hasAnyRole('ADMIN', 'STAFF') and
            @permissionService.has(
                authentication, 'SETTINGS_MANAGE'
            )
            """)
    public Object updateSettings(
            @RequestBody Map<String, String> values) {

        service.updateSettings(values);

        return Map.of(
                "message", "Settings updated"
        );
    }
}
