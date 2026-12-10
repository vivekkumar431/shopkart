
package com.shopkart.controller;

import com.shopkart.service.AuditService;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/v1/admin")
public class AdminAuditController {

    private final AuditService service;

    // Constructor Dependency Injection

    public AdminAuditController(AuditService service) {
        this.service = service;
    }

    // Fetch Audit Logs

    @GetMapping("/audit-logs")
    @PreAuthorize("""
            hasAnyRole('ADMIN', 'STAFF')
            and @permissionService.has(authentication, 'AUDIT_READ')
            """)
    public Map<String, Object> auditLogs(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {

        return service.logs(page, size);
    }

}
