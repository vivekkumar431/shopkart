package com.shopkart.controller;

import com.shopkart.dto.*;
import com.shopkart.service.CatalogService;

import jakarta.validation.Valid;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/v1/admin")
@PreAuthorize("""
        @permissionService.has(
        authentication,
        'PRODUCT_READ'
        )
        """)
public class AdminCatalogController {

    private final CatalogService service;

    public AdminCatalogController(CatalogService service) {
        this.service = service;
    }

    @GetMapping("/categories")
    public Object categories() {
        return service.categories();
    }

    @PostMapping("/categories")
    public Object createCategory(
            @Valid @RequestBody CategoryRequest request) {
        return Map.of(
                "id", service.saveCategory(null, request));
    }

    @PutMapping("/categories/{id}")
    public Object updateCategory(
            @PathVariable long id,
            @Valid @RequestBody CategoryRequest request) {
        return Map.of(
                "id", service.saveCategory(id, request));
    }

    @GetMapping("/brands")
    public Object brands() {
        return service.brands();
    }

    @PostMapping("/brands")
    public Object createBrand(
            @Valid @RequestBody BrandRequest request) {
        return Map.of(
                "id", service.saveBrand(null, request));
    }

    @PutMapping("/brands/{id}")
    public Object updateBrand(
            @PathVariable long id,
            @Valid @RequestBody BrandRequest request) {
        return Map.of(
                "id", service.saveBrand(id, request));
    }

    @GetMapping("/products")
    public Object products(
            @RequestParam(defaultValue = "") String search,
            @RequestParam(required = false) Long categoryId,
            @RequestParam(required = false) Long brandId,
            @RequestParam(required = false) String status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {

        return service.products(
                search, categoryId, brandId,
                status, page, size, false);
    }

    @GetMapping("/products/{id}")
    public Object product(@PathVariable long id) {
        return service.details(id, false);
    }

    @PostMapping("/products")
    public Object createProduct(
            @Valid @RequestBody ProductRequest request) {
        return Map.of(
                "id", service.saveProduct(null, request));
    }

    @PutMapping("/products/{id}")
    public Object updateProduct(
            @PathVariable long id,
            @Valid @RequestBody ProductRequest request) {
        return Map.of(
                "id", service.saveProduct(id, request));
    }

    @DeleteMapping("/products/{id}")
    public Object archiveProduct(@PathVariable long id) {

        service.archiveProduct(id);

        return Map.of(
                "message", "Product archived successfully");
    }

    @PostMapping("/products/{id}/variants")
    public Object createVariant(
            @PathVariable long id,
            @Valid @RequestBody VariantRequest request) {
        return Map.of(
                "id", service.saveVariant(id, null, request));
    }

    @PutMapping("/products/{id}/variants/{variantId}")
    public Object updateVariant(
            @PathVariable long id,
            @PathVariable long variantId,
            @Valid @RequestBody VariantRequest request) {
        return Map.of(
                "id", service.saveVariant(id, variantId, request));
    }
}