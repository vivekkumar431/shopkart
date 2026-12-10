package com.shopkart.controller;

import com.shopkart.service.StorefrontService;

import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1")
public class PublicCatalogController {

    private final StorefrontService service;

    public PublicCatalogController(
        StorefrontService service
    ) {
        this.service = service;
    }

    @GetMapping("/categories")
    public Object categories() {

        return service.categories();
    }

    @GetMapping("/brands")
    public Object brands() {

        return service.brands();
    }
}