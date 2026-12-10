package com.shopkart.service;

import com.shopkart.repository.CatalogRepository;

import org.springframework.stereotype.Service;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.*;

@Service
public class StorefrontService {

    private final CatalogRepository repo;

    public StorefrontService(CatalogRepository repo) {
        this.repo = repo;
    }

    private static final String CATEGORY_CTE = """
        WITH RECURSIVE visible_categories AS (
            SELECT id, parent_id, name, slug
            FROM categories
            WHERE parent_id IS NULL AND active = TRUE

            UNION ALL

            SELECT c.id, c.parent_id, c.name, c.slug
            FROM categories c
            JOIN visible_categories vc
                ON c.parent_id = vc.id
            WHERE c.active = TRUE
        )
        """;

    public List<Map<String, Object>> categories() {

        return repo.list(CATEGORY_CTE + """
            SELECT *
            FROM visible_categories
            ORDER BY name
        """);
    }

    public List<Map<String, Object>> brands() {

        return repo.list("""
            SELECT id, name
            FROM brands
            WHERE active = TRUE
            ORDER BY name
        """);
    }

    public Map<String, Object> products(
        String search,
        Long categoryId,
        Long brandId,
        BigDecimal minPrice,
        BigDecimal maxPrice,
        boolean featured,
        String sort,
        int page,
        int size
    ) {

        if ((minPrice != null && minPrice.signum() < 0)
            || (maxPrice != null && maxPrice.signum() < 0)
            || (minPrice != null && maxPrice != null
                && minPrice.compareTo(maxPrice) > 0)) {

            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Invalid price range"
            );
        }

        page = Math.max(0, page);
        size = Math.min(Math.max(size, 1), 100);

        List<Object> params = new ArrayList<>();

        String cte = CATEGORY_CTE;

        if (categoryId != null) {

            cte += """
                , selected_categories AS (
                    SELECT id
                    FROM visible_categories
                    WHERE id = ?

                    UNION ALL

                    SELECT c.id
                    FROM visible_categories c
                    JOIN selected_categories sc
                        ON c.parent_id = sc.id
                )
                """;

            params.add(categoryId);
        }

        String from = """
            FROM products p
            JOIN visible_categories c
                ON p.category_id = c.id
            JOIN brands b
                ON p.brand_id = b.id
            JOIN (
                SELECT product_id,
                    MIN(selling_price) AS price
                FROM product_variants
                WHERE active = TRUE
                GROUP BY product_id
            ) v ON v.product_id = p.id
            """;

        StringBuilder where = new StringBuilder("""
            WHERE p.status = 'ACTIVE'
            AND b.active = TRUE
            """);

        if (search != null && !search.isBlank()) {

            where.append("""
                AND (
                    p.name LIKE ?
                    OR p.description LIKE ?
                )
                """);

            params.add("%" + search.trim() + "%");
            params.add("%" + search.trim() + "%");
        }

        if (categoryId != null) {

            where.append("""
                AND p.category_id IN (
                    SELECT id FROM selected_categories
                )
                """);
        }

        if (brandId != null) {

            where.append(" AND p.brand_id = ? ");
            params.add(brandId);
        }

        if (minPrice != null) {

            where.append(" AND v.price >= ? ");
            params.add(minPrice);
        }

        if (maxPrice != null) {

            where.append(" AND v.price <= ? ");
            params.add(maxPrice);
        }

        if (featured) {
            where.append(" AND p.featured = TRUE ");
        }

        String orderBy = switch (sort) {

            case "price_asc" ->
                "v.price ASC, p.id DESC";

            case "price_desc" ->
                "v.price DESC, p.id DESC";

            case "name_asc" ->
                "p.name ASC, p.id DESC";

            case "name_desc" ->
                "p.name DESC, p.id DESC";

            default ->
                "p.created_at DESC, p.id DESC";
        };

        long total = repo.count(
            cte + " SELECT COUNT(*) " + from + where,
            params.toArray()
        );

        params.add(size);
        params.add((long) page * size);

        var content = repo.list(
            cte + """
                SELECT p.id, p.name, p.slug,
                    p.description, p.featured,
                    c.name AS category_name,
                    b.name AS brand_name,
                    v.price,
                    (
                        SELECT image_url
                        FROM product_images i
                        WHERE i.product_id = p.id
                        ORDER BY i.id
                        LIMIT 1
                    ) AS image_url
                """
                + from + where
                + " ORDER BY " + orderBy
                + " LIMIT ? OFFSET ?",
            params.toArray()
        );

        return Map.of(
            "content", content,
            "page", page,
            "size", size,
            "totalElements", total,
            "totalPages", (total + size - 1) / size
        );
    }

    public Map<String, Object> details(long id) {

        var product = repo.one(
            CATEGORY_CTE + """
                SELECT p.id, p.name, p.slug,
                    p.description, p.featured,
                    c.id AS category_id,
                    c.name AS category_name,
                    b.name AS brand_name
                FROM products p
                JOIN visible_categories c
                    ON p.category_id = c.id
                JOIN brands b
                    ON p.brand_id = b.id
                WHERE p.id = ?
                    AND p.status = 'ACTIVE'
                    AND b.active = TRUE
                    AND EXISTS (
                        SELECT 1
                        FROM product_variants v
                        WHERE v.product_id = p.id
                        AND v.active = TRUE
                    )
                """,
            id
        );

        var variants = repo.list("""
            SELECT v.id, v.sku, v.size, v.color,
                v.mrp, v.selling_price,
                i.quantity - i.reserved_quantity
                    AS available_stock
            FROM product_variants v
            JOIN inventory i
                ON i.variant_id = v.id
            WHERE v.product_id = ?
                AND v.active = TRUE
            ORDER BY v.id
            """, id);

        var images = repo.list("""
            SELECT id, image_url
            FROM product_images
            WHERE product_id = ?
            ORDER BY id
            """, id);

        return Map.of(
            "product", product,
            "variants", variants,
            "images", images
        );
    }
}