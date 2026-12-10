
package com.shopkart.service;

import com.shopkart.dto.BannerRequest;
import com.shopkart.dto.CmsPageRequest;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.dao.DuplicateKeyException;

import java.net.URI;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

@Service
public class ContentService {

    private final JdbcTemplate jdbc;


    // =====================================================
    // 1. CONSTRUCTOR
    // =====================================================

    public ContentService(JdbcTemplate jdbc) {

        this.jdbc = jdbc;
    }


    // =====================================================
    // 2. GET BANNERS
    // =====================================================

    public List<Map<String, Object>> banners(
            boolean publicOnly
    ) {

        String sql = """
                SELECT
                    id,
                    title,
                    subtitle,
                    image_url,
                    target_url,
                    button_text,
                    display_order,
                    active,
                    starts_at,
                    ends_at,
                    created_at
                FROM banners
                """;


        // Public storefront should only display
        // active and currently scheduled banners.

        if (publicOnly) {

            sql += """
                    WHERE active = TRUE
                    AND (
                        starts_at IS NULL
                        OR starts_at <= CURRENT_TIMESTAMP
                    )
                    AND (
                        ends_at IS NULL
                        OR ends_at > CURRENT_TIMESTAMP
                    )
                    """;
        }


        sql += """
                ORDER BY display_order ASC, id ASC
                """;

        return jdbc.queryForList(sql);
    }


    // =====================================================
    // 3. CREATE OR UPDATE BANNER
    // =====================================================

    public void saveBanner(
            Long id,
            BannerRequest r
    ) {

        validateBanner(r);

        Object[] values = {

                r.title().trim(),

                r.subtitle(),

                r.imageUrl(),

                r.targetUrl(),

                r.buttonText(),

                r.displayOrder(),

                r.active(),

                r.startsAt(),

                r.endsAt()
        };


        // ---------------------------------------------
        // CREATE NEW BANNER
        // ---------------------------------------------

        if (id == null) {

            jdbc.update("""
                    INSERT INTO banners (
                        title,
                        subtitle,
                        image_url,
                        target_url,
                        button_text,
                        display_order,
                        active,
                        starts_at,
                        ends_at
                    )
                    VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)
                    """,
                    values
            );

        } else {


            // -----------------------------------------
            // UPDATE EXISTING BANNER
            // -----------------------------------------

            requireBanner(id);

            Object[] args = Arrays.copyOf(
                    values,
                    values.length + 1
            );

            args[values.length] = id;

            jdbc.update("""
                    UPDATE banners SET
                        title = ?,
                        subtitle = ?,
                        image_url = ?,
                        target_url = ?,
                        button_text = ?,
                        display_order = ?,
                        active = ?,
                        starts_at = ?,
                        ends_at = ?
                    WHERE id = ?
                    """,
                    args
            );
        }
    }


    // =====================================================
    // 4. VALIDATE BANNER
    // =====================================================

    private void validateBanner(BannerRequest r) {

        if (r == null) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Banner request is required"
            );
        }


        // ---------------------------------------------
        // VALIDATE BANNER TITLE
        // ---------------------------------------------

        if (r.title() == null || r.title().isBlank()) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Banner title is required"
            );
        }


        // ---------------------------------------------
        // VALIDATE CLOUDINARY IMAGE URL
        // ---------------------------------------------

        if (r.imageUrl() == null
                || r.imageUrl().isBlank()) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Image URL is required"
            );
        }

        try {

            URI uri = URI.create(r.imageUrl());

            boolean validImageUrl =

                    "https".equalsIgnoreCase(
                            uri.getScheme()
                    )

                    && "res.cloudinary.com".equalsIgnoreCase(
                            uri.getHost()
                    )

                    && uri.getUserInfo() == null

                    && (
                        uri.getPort() == -1
                        || uri.getPort() == 443
                    )

                    && uri.getPath() != null

                    && !uri.getPath().isBlank()

                    && !"/".equals(uri.getPath());


            if (!validImageUrl) {

                throw new IllegalArgumentException(
                        "Invalid image URL"
                );
            }

        } catch (IllegalArgumentException ex) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid Cloudinary image URL"
            );
        }


        // ---------------------------------------------
        // VALIDATE INTERNAL TARGET URL
        // ---------------------------------------------

        String target = r.targetUrl();

        if (target != null && !target.isBlank()) {

            try {

                URI targetUri = URI.create(target);

                String decodedPath =
                        targetUri.getPath();

                boolean validTarget =

                        target.startsWith("/")

                        && !target.startsWith("//")

                        && targetUri.getScheme() == null

                        && targetUri.getRawAuthority() == null

                        && decodedPath != null

                        && !decodedPath.startsWith("//")

                        && !decodedPath.contains("\\")

                        && !decodedPath.contains("%")

                        && decodedPath.chars().noneMatch(
                                Character::isISOControl
                        )

                        && target.matches(
                                "^/[A-Za-z0-9/_?&=.%#-]*$"
                        );


                if (!validTarget) {

                    throw new IllegalArgumentException(
                            "Invalid target URL"
                    );
                }

            } catch (IllegalArgumentException ex) {

                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Only internal target URLs are allowed"
                );
            }
        }


        // ---------------------------------------------
        // VALIDATE DISPLAY ORDER
        // ---------------------------------------------

        if (r.displayOrder() < 0) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Display order cannot be negative"
            );
        }


        // ---------------------------------------------
        // VALIDATE BANNER SCHEDULE
        // ---------------------------------------------

        if (r.startsAt() != null
                && r.endsAt() != null
                && !r.endsAt().isAfter(r.startsAt())) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid banner schedule"
            );
        }
    }


    // =====================================================
    // 5. DISABLE BANNER
    // =====================================================

    public void disableBanner(long id) {

        requireBanner(id);

        jdbc.update("""
                UPDATE banners
                SET active = FALSE
                WHERE id = ?
                """,
                id
        );
    }


    // =====================================================
    // 6. CHECK BANNER EXISTS
    // =====================================================

    private void requireBanner(long id) {

        Long count = jdbc.queryForObject("""
                SELECT COUNT(*)
                FROM banners
                WHERE id = ?
                """,
                Long.class,
                id
        );

        if (count == null || count == 0) {

            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Banner not found"
            );
        }
    }


    // =====================================================
    // 7. GET ALL CMS PAGES
    // =====================================================

    public List<Map<String, Object>> pages() {

        return jdbc.queryForList("""
                SELECT
                    id,
                    title,
                    slug,
                    content,
                    meta_title,
                    meta_description,
                    published,
                    updated_at
                FROM cms_pages
                ORDER BY id DESC
                """);
    }


    // =====================================================
    // 8. GET PUBLIC CMS PAGE
    // =====================================================

    public Map<String, Object> publicPage(
            String slug
    ) {

        List<Map<String, Object>> rows =
                jdbc.queryForList("""
                        SELECT
                            title,
                            slug,
                            content,
                            meta_title,
                            meta_description
                        FROM cms_pages
                        WHERE slug = ?
                        AND published = TRUE
                        """,
                        slug
                );


        if (rows.isEmpty()) {

            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Page not found"
            );
        }

        return rows.get(0);
    }


    // =====================================================
    // 9. CREATE OR UPDATE CMS PAGE
    // =====================================================

    public void savePage(
            Long id,
            CmsPageRequest r
    ) {

        validatePage(r);

        try {

            // -----------------------------------------
            // CREATE NEW CMS PAGE
            // -----------------------------------------

            if (id == null) {

                jdbc.update("""
                        INSERT INTO cms_pages (
                            title,
                            slug,
                            content,
                            meta_title,
                            meta_description,
                            published
                        )
                        VALUES (?, ?, ?, ?, ?, ?)
                        """,

                        r.title().trim(),
                        r.slug(),
                        r.content(),
                        r.metaTitle(),
                        r.metaDescription(),
                        r.published()
                );

            } else {


                // -------------------------------------
                // UPDATE EXISTING CMS PAGE
                // -------------------------------------

                requirePage(id);

                jdbc.update("""
                        UPDATE cms_pages SET
                            title = ?,
                            slug = ?,
                            content = ?,
                            meta_title = ?,
                            meta_description = ?,
                            published = ?
                        WHERE id = ?
                        """,

                        r.title().trim(),
                        r.slug(),
                        r.content(),
                        r.metaTitle(),
                        r.metaDescription(),
                        r.published(),
                        id
                );
            }

        } catch (DuplicateKeyException ex) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "CMS page slug already exists"
            );
        }
    }


    // =====================================================
    // 10. VALIDATE CMS PAGE
    // =====================================================

    private void validatePage(CmsPageRequest r) {

        if (r == null) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "CMS page request is required"
            );
        }


        // Validate page title.

        if (r.title() == null
                || r.title().isBlank()) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Page title is required"
            );
        }


        // Validate SEO-friendly slug.

        if (r.slug() == null
                || r.slug().length() > 200
                || !r.slug().matches(
                        "^[a-z0-9]+(?:-[a-z0-9]+)*$"
                )) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid page slug"
            );
        }


        // Validate page content.

        if (r.content() == null
                || r.content().isBlank()) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Page content is required"
            );
        }
    }


    // =====================================================
    // 11. CHECK CMS PAGE EXISTS
    // =====================================================

    private void requirePage(long id) {

        Long count = jdbc.queryForObject("""
                SELECT COUNT(*)
                FROM cms_pages
                WHERE id = ?
                """,
                Long.class,
                id
        );

        if (count == null || count == 0) {

            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "CMS page not found"
            );
        }
    }
}
