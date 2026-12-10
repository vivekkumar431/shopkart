
package com.shopkart.controller;

import com.shopkart.dto.admin.CouponRequest;
import com.shopkart.service.CouponService;

import jakarta.validation.Valid;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/v1/admin/coupons")
public class AdminCouponController {

    // =====================================================
    // 1. DEPENDENCY
    // =====================================================

    private final CouponService service;

    // =====================================================
    // 2. CONSTRUCTOR DEPENDENCY INJECTION
    // =====================================================

    public AdminCouponController(CouponService service) {

        this.service = service;
    }

    // =====================================================
    // 3. GET ALL COUPONS
    // =====================================================

    @GetMapping
    @PreAuthorize("""
            hasAnyRole('ADMIN', 'STAFF')
            and @permissionService.has(
                authentication, 'COUPON_READ'
            )
            """)
    public Object coupons() {

        return service.coupons();
    }

    // =====================================================
    // 4. CREATE COUPON
    // =====================================================

    @PostMapping
    @PreAuthorize("""
            hasAnyRole('ADMIN', 'STAFF')
            and @permissionService.has(
                authentication, 'COUPON_MANAGE'
            )
            """)
    public Object create(
            @Valid @RequestBody CouponRequest request) {

        service.save(null, request);

        return Map.of(
                "message", "Coupon created");
    }

    // =====================================================
    // 5. UPDATE COUPON
    // =====================================================

    @PutMapping("/{id}")
    @PreAuthorize("""
            hasAnyRole('ADMIN', 'STAFF')
            and @permissionService.has(
                authentication, 'COUPON_MANAGE'
            )
            """)
    public Object update(
            @PathVariable long id,
            @Valid @RequestBody CouponRequest request) {

        service.save(id, request);

        return Map.of(
                "message", "Coupon updated");
    }

    // =====================================================
    // 6. DEACTIVATE COUPON
    // =====================================================

    @DeleteMapping("/{id}")
    @PreAuthorize("""
            hasAnyRole('ADMIN', 'STAFF')
            and @permissionService.has(
                authentication, 'COUPON_MANAGE'
            )
            """)
    public Object deactivate(@PathVariable long id) {

        service.deactivate(id);

        return Map.of(
                "message", "Coupon deactivated");
    }
}
