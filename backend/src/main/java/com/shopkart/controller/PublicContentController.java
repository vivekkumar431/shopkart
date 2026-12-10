
package com.shopkart.controller;

import com.shopkart.service.ContentService;
import com.shopkart.service.StoreSettingsService;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/content")
public class PublicContentController {

    private final ContentService service;
    private final StoreSettingsService settings;

    // =====================================================
    // 1. CONSTRUCTOR
    // =====================================================

    public PublicContentController(
            ContentService service,
            StoreSettingsService settings) {
        this.service = service;
        this.settings = settings;
    }

    @GetMapping("/settings")
    public Object settings() {
        return settings.publicSettings();
    }
    // =====================================================
    // 2. GET ACTIVE PUBLIC BANNERS
    // =====================================================

    @GetMapping("/banners")
    public List<Map<String, Object>> banners() {

        return service.banners(true);
    }

    // =====================================================
    // 3. GET PUBLISHED CMS PAGE BY SLUG
    // =====================================================

    @GetMapping("/pages/{slug}")
    public Map<String, Object> page(

            @PathVariable("slug") String slug) {

        return service.publicPage(slug);
    }
}
