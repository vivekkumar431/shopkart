package com.shopkart.controller;

import com.shopkart.dto.StockRequest;
import com.shopkart.service.InventoryService;

import jakarta.validation.Valid;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/admin/inventory")
@PreAuthorize("hasRole('ADMIN')")
public class AdminInventoryController {

    private final InventoryService service;

    public AdminInventoryController(
            InventoryService service) {
        this.service = service;
    }

    @GetMapping
    public Object inventory(
            @RequestParam(defaultValue = "false") boolean lowStock) {
        return service.inventory(lowStock);
    }

    @PostMapping("/{variantId}/adjust")
    public Object adjustStock(
            @PathVariable long variantId,
            @Valid @RequestBody StockRequest request,
            Authentication authentication) {

        return service.adjustStock(
                variantId,
                request,
                authentication.getName());
    }

    @GetMapping("/{variantId}/history")
    public Object history(
            @PathVariable long variantId) {
        return service.history(variantId);
    }
}