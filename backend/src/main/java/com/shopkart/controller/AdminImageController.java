package com.shopkart.controller;

import com.shopkart.service.CloudinaryService;

import org.springframework.http.MediaType;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.Map;

@RestController
@RequestMapping("/api/v1/admin/products/{productId}/images")
@PreAuthorize("hasRole('ADMIN')")
public class AdminImageController {

    private final CloudinaryService service;

    public AdminImageController(CloudinaryService service) {
        this.service = service;
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public Object upload(
            @PathVariable long productId,
            @RequestParam("file") MultipartFile file) {
        return service.upload(productId, file);
    }

    @DeleteMapping("/{imageId}")
    public Object delete(
            @PathVariable long productId,
            @PathVariable long imageId) {

        service.delete(productId, imageId);

        return Map.of(
                "message", "Image deleted successfully");
    }
}