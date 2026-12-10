
package com.shopkart.controller;

import com.shopkart.service.PaymentReconciliationService;

import org.springframework.security.access.prepost.PreAuthorize;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/admin/reconciliation")
@PreAuthorize("""
        hasAnyRole('ADMIN', 'STAFF')
        and
        @permissionService.has(
            authentication, 'PAYMENT_RECONCILE'
        )
        """)
public class AdminReconciliationController {

    private final PaymentReconciliationService service;


    // =====================================================
    // 1. CONSTRUCTOR
    // =====================================================

    public AdminReconciliationController(
            PaymentReconciliationService service
    ) {

        this.service = service;
    }


    // =====================================================
    // 2. GET RECONCILIATION HISTORY
    // =====================================================

    @GetMapping
    public List<Map<String, Object>> history() {

        return service.history();
    }


    // =====================================================
    // 3. RECONCILE PAYMENT BY ID
    // =====================================================

    @PostMapping("/{paymentId}")
    public Map<String, Object> reconcile(

            @PathVariable("paymentId")
            long paymentId
    ) {

        return service.reconcile(paymentId);
    }
}
