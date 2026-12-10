package com.shopkart.dto;

import jakarta.validation.constraints.*;

public record CmsPageRequest(
        @NotBlank @Size(max = 200) String title,
        @NotBlank @Size(max = 200) @Pattern(regexp = "^[a-z0-9]+(?:-[a-z0-9]+)*$") String slug,
        @NotBlank @Size(max = 100000) String content,
        @Size(max = 200) String metaTitle,
        @Size(max = 500) String metaDescription,
        boolean published) {
}
