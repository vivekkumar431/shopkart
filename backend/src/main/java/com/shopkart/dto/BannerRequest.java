
package com.shopkart.dto;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;

public record BannerRequest(

        // Banner title
        @NotBlank(message = "Banner title is required")
        @Size(
                max = 200,
                message = "Title cannot exceed 200 characters"
        )
        String title,

        // Banner subtitle
        @Size(
                max = 500,
                message = "Subtitle cannot exceed 500 characters"
        )
        String subtitle,

        // Banner image URL
        @NotBlank(message = "Image URL is required")
        @Size(
                max = 1000,
                message = "Image URL cannot exceed 1000 characters"
        )
        String imageUrl,

        // Redirect URL
        @Size(
                max = 500,
                message = "Target URL cannot exceed 500 characters"
        )
        String targetUrl,

        // Call-to-action button text
        @Size(
                max = 100,
                message = "Button text cannot exceed 100 characters"
        )
        String buttonText,

        // Banner display position
        @Min(
                value = 0,
                message = "Display order cannot be negative"
        )
        int displayOrder,

        // Banner activation status
        boolean active,

        // Banner scheduling
        LocalDateTime startsAt,

        LocalDateTime endsAt

) {

    // =====================================================
    // BANNER DATE RANGE VALIDATION
    // =====================================================

    @AssertTrue(
            message = "End date must be after start date"
    )
    public boolean isDateRangeValid() {

        if (startsAt == null || endsAt == null) {
            return true;
        }

        return endsAt.isAfter(startsAt);
    }
}
