
package com.shopkart.controller;

import com.shopkart.dto.BannerRequest;
import com.shopkart.dto.CmsPageRequest;
import com.shopkart.service.ContentService;

import jakarta.validation.Valid;

import org.springframework.security.access.prepost.PreAuthorize;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/admin/content")
public class AdminContentController {

    private final ContentService service;


    // =====================================================
    // 1. CONSTRUCTOR
    // =====================================================

    public AdminContentController(
            ContentService service
    ) {

        this.service = service;
    }


    // =====================================================
    // 2. GET ALL BANNERS
    // =====================================================

    @GetMapping("/banners")
    @PreAuthorize("""
            hasAnyRole('ADMIN', 'STAFF')
            and
            @permissionService.has(
                authentication, 'CMS_READ'
            )
            """)
    public List<Map<String, Object>> banners() {

        return service.banners(false);
    }


    // =====================================================
    // 3. CREATE BANNER
    // =====================================================

    @PostMapping("/banners")
    @PreAuthorize("""
            hasAnyRole('ADMIN', 'STAFF')
            and
            @permissionService.has(
                authentication, 'BANNER_MANAGE'
            )
            """)
    public Map<String, String> createBanner(

            @Valid
            @RequestBody BannerRequest request
    ) {

        service.saveBanner(null, request);

        return Map.of(
                "message",
                "Banner created"
        );
    }


    // =====================================================
    // 4. UPDATE BANNER
    // =====================================================

    @PutMapping("/banners/{id}")
    @PreAuthorize("""
            hasAnyRole('ADMIN', 'STAFF')
            and
            @permissionService.has(
                authentication, 'BANNER_MANAGE'
            )
            """)
    public Map<String, String> updateBanner(

            @PathVariable("id") long id,

            @Valid
            @RequestBody BannerRequest request
    ) {

        service.saveBanner(id, request);

        return Map.of(
                "message",
                "Banner updated"
        );
    }


    // =====================================================
    // 5. DISABLE BANNER
    // =====================================================

    @DeleteMapping("/banners/{id}")
    @PreAuthorize("""
            hasAnyRole('ADMIN', 'STAFF')
            and
            @permissionService.has(
                authentication, 'BANNER_MANAGE'
            )
            """)
    public Map<String, String> disableBanner(

            @PathVariable("id") long id
    ) {

        service.disableBanner(id);

        return Map.of(
                "message",
                "Banner disabled"
        );
    }


    // =====================================================
    // 6. GET ALL CMS PAGES
    // =====================================================

    @GetMapping("/pages")
    @PreAuthorize("""
            hasAnyRole('ADMIN', 'STAFF')
            and
            @permissionService.has(
                authentication, 'CMS_READ'
            )
            """)
    public List<Map<String, Object>> pages() {

        return service.pages();
    }


    // =====================================================
    // 7. CREATE CMS PAGE
    // =====================================================

    @PostMapping("/pages")
    @PreAuthorize("""
            hasAnyRole('ADMIN', 'STAFF')
            and
            @permissionService.has(
                authentication, 'CMS_MANAGE'
            )
            """)
    public Map<String, String> createPage(

            @Valid
            @RequestBody CmsPageRequest request
    ) {

        service.savePage(null, request);

        return Map.of(
                "message",
                "Page created"
        );
    }


    // =====================================================
    // 8. UPDATE CMS PAGE
    // =====================================================

    @PutMapping("/pages/{id}")
    @PreAuthorize("""
            hasAnyRole('ADMIN', 'STAFF')
            and
            @permissionService.has(
                authentication, 'CMS_MANAGE'
            )
            """)
    public Map<String, String> updatePage(

            @PathVariable("id") long id,

            @Valid
            @RequestBody CmsPageRequest request
    ) {

        service.savePage(id, request);

        return Map.of(
                "message",
                "Page updated"
        );
    }
}
