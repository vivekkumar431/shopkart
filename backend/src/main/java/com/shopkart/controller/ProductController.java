package com.shopkart.controller;

import com.shopkart.service.StorefrontService;

import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;

@RestController
@RequestMapping("/api/v1/products")
public class ProductController {

    private final StorefrontService service;

    public ProductController(StorefrontService service) {
        this.service = service;
    }

    @GetMapping
    public Object products(

        @RequestParam(defaultValue = "")
        String search,

        @RequestParam(required = false)
        Long categoryId,

        @RequestParam(required = false)
        Long brandId,

        @RequestParam(required = false)
        BigDecimal minPrice,

        @RequestParam(required = false)
        BigDecimal maxPrice,

        @RequestParam(defaultValue = "false")
        boolean featured,

        @RequestParam(defaultValue = "latest")
        String sort,

        @RequestParam(defaultValue = "0")
        int page,

        @RequestParam(defaultValue = "12")
        int size

    ) {

        return service.products(
            search,
            categoryId,
            brandId,
            minPrice,
            maxPrice,
            featured,
            sort,
            page,
            size
        );
    }

    @GetMapping("/{id}")
    public Object product(@PathVariable long id) {

        return service.details(id);
    }
}