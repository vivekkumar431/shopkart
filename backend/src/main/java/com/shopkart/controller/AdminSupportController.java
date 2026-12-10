
package com.shopkart.controller;

import com.shopkart.dto.SupportReplyRequest;
import com.shopkart.service.SupportService;

import jakarta.validation.Valid;

import org.springframework.security.core.Authentication;
import org.springframework.security.access.prepost.PreAuthorize;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/admin/support")
public class AdminSupportController {

    private final SupportService service;

    // =====================================================
    // 1. CONSTRUCTOR
    // =====================================================

    public AdminSupportController(SupportService service) {
        this.service = service;
    }

    // =====================================================
    // 2. GET ALL SUPPORT TICKETS
    // =====================================================

    @GetMapping
    @PreAuthorize("""
            hasAnyRole('ADMIN', 'STAFF')
            and @permissionService.has(
                authentication, 'SUPPORT_READ'
            )
            """)
    public List<Map<String, Object>> tickets(
            Authentication auth
    ) {

        return service.tickets(
                auth.getName(),
                true
        );
    }

    // =====================================================
    // 3. GET SUPPORT TICKET DETAILS
    // =====================================================

    @GetMapping("/{id}")
    @PreAuthorize("""
            hasAnyRole('ADMIN', 'STAFF')
            and @permissionService.has(
                authentication, 'SUPPORT_READ'
            )
            """)
    public Map<String, Object> details(
            @PathVariable("id") long id,
            Authentication auth
    ) {

        return service.details(
                id,
                auth.getName(),
                true
        );
    }

    // =====================================================
    // 4. REPLY TO SUPPORT TICKET
    // =====================================================

    @PostMapping("/{id}/reply")
    @PreAuthorize("""
            hasAnyRole('ADMIN', 'STAFF')
            and @permissionService.has(
                authentication, 'SUPPORT_MANAGE'
            )
            """)
    public Map<String, String> reply(
            @PathVariable("id") long id,
            @Valid @RequestBody SupportReplyRequest request,
            Authentication auth
    ) {

        service.reply(
                id,
                auth.getName(),
                request.message(),
                true
        );

        return Map.of(
                "message",
                "Reply added"
        );
    }

    // =====================================================
    // 5. CLOSE SUPPORT TICKET
    // =====================================================

    @PatchMapping("/{id}/close")
    @PreAuthorize("""
            hasAnyRole('ADMIN', 'STAFF')
            and @permissionService.has(
                authentication, 'SUPPORT_MANAGE'
            )
            """)
    public Map<String, String> close(
            @PathVariable("id") long id,
            Authentication auth
    ) {

        service.close(
                id,
                auth.getName()
        );

        return Map.of(
                "message",
                "Ticket closed"
        );
    }
}
