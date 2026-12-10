
package com.shopkart.controller;

import com.shopkart.dto.SupportTicketRequest;
import com.shopkart.dto.SupportReplyRequest;
import com.shopkart.service.SupportService;

import jakarta.validation.Valid;

import org.springframework.security.core.Authentication;
import org.springframework.security.access.prepost.PreAuthorize;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/support")
@PreAuthorize("hasRole('CUSTOMER')")
public class SupportController {

    private final SupportService service;

    // =====================================================
    // 1. CONSTRUCTOR
    // =====================================================

    public SupportController(SupportService service) {
        this.service = service;
    }

    // =====================================================
    // 2. GET CUSTOMER SUPPORT TICKETS
    // =====================================================

    @GetMapping
    public List<Map<String, Object>> tickets(
            Authentication auth
    ) {

        return service.tickets(
                auth.getName(),
                false
        );
    }

    // =====================================================
    // 3. CREATE SUPPORT TICKET
    // =====================================================

    @PostMapping
    public Map<String, Long> create(
            @Valid @RequestBody SupportTicketRequest request,
            Authentication auth
    ) {

        long ticketId = service.create(
                auth.getName(),
                request
        );

        return Map.of(
                "id", ticketId
        );
    }

    // =====================================================
    // 4. GET SUPPORT TICKET DETAILS
    // =====================================================

    @GetMapping("/{id}")
    public Map<String, Object> details(
            @PathVariable("id") long id,
            Authentication auth
    ) {

        return service.details(
                id,
                auth.getName(),
                false
        );
    }

    // =====================================================
    // 5. REPLY TO SUPPORT TICKET
    // =====================================================

    @PostMapping("/{id}/reply")
    public Map<String, String> reply(
            @PathVariable("id") long id,
            @Valid @RequestBody SupportReplyRequest request,
            Authentication auth
    ) {

        service.reply(
                id,
                auth.getName(),
                request.message(),
                false
        );

        return Map.of(
                "message",
                "Reply added"
        );
    }
}
