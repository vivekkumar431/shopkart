package com.shopkart.service;

import com.shopkart.dto.*;
import com.shopkart.repository.CatalogRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.*;

@Service
public class CatalogService {

    private final CatalogRepository repo;

    public CatalogService(CatalogRepository repo) {
        this.repo = repo;
    }

    // CATEGORY MANAGEMENT

    public List<Map<String, Object>> categories() {

        return repo.list("""
            SELECT c.*, p.name AS parent_name
            FROM categories c
            LEFT JOIN categories p ON c.parent_id = p.id
            ORDER BY c.name
        """);
    }

    @Transactional
    public long saveCategory(
        Long id,
        CategoryRequest request
    ) {

        // Serialize hierarchy modifications.
        repo.list("""
            SELECT id FROM categories
            ORDER BY id FOR UPDATE
        """);

        if (id != null) {
            repo.one(
                "SELECT id FROM categories WHERE id = ?",
                id
            );
        }

        Long parent = request.parentId();

        Set<Long> visited = new HashSet<>();

        while (parent != null) {

            if (parent.equals(id) || !visited.add(parent)) {
                throw badRequest(
                    "Circular category relationship"
                );
            }

            var row = repo.one(
                "SELECT parent_id FROM categories WHERE id = ?",
                parent
            );

            Object next = row.get("parent_id");

            parent = next == null
                ? null
                : ((Number) next).longValue();
        }

        if (id == null) {

            return repo.insert("""
                INSERT INTO categories
                (name, slug, description, parent_id, active)
                VALUES (?, ?, ?, ?, ?)
            """,
                request.name(),
                request.slug(),
                request.description(),
                request.parentId(),
                request.active()
            );
        }

        repo.update("""
            UPDATE categories
            SET name = ?, slug = ?, description = ?,
                parent_id = ?, active = ?
            WHERE id = ?
        """,
            request.name(),
            request.slug(),
            request.description(),
            request.parentId(),
            request.active(),
            id
        );

        return id;
    }

    // BRAND MANAGEMENT

    public List<Map<String, Object>> brands() {

        return repo.list(
            "SELECT * FROM brands ORDER BY name"
        );
    }

    @Transactional
    public long saveBrand(Long id, BrandRequest request) {

        if (id == null) {

            return repo.insert("""
                INSERT INTO brands
                (name, description, active)
                VALUES (?, ?, ?)
            """,
                request.name(),
                request.description(),
                request.active()
            );
        }

        repo.one(
            "SELECT id FROM brands WHERE id = ?",
            id
        );

        repo.update("""
            UPDATE brands
            SET name = ?, description = ?, active = ?
            WHERE id = ?
        """,
            request.name(),
            request.description(),
            request.active(),
            id
        );

        return id;
    }

    // PRODUCT MANAGEMENT

    @Transactional
    public long saveProduct(
        Long id,
        ProductRequest request
    ) {

        repo.one(
            "SELECT id FROM categories WHERE id = ?",
            request.categoryId()
        );

        repo.one(
            "SELECT id FROM brands WHERE id = ?",
            request.brandId()
        );

        if (id == null) {

            if ("ACTIVE".equals(request.status())) {
                throw badRequest(
                    "Create a draft and add variants first"
                );
            }

            return repo.insert("""
                INSERT INTO products
                (name, slug, description, category_id,
                 brand_id, status, featured)
                VALUES (?, ?, ?, ?, ?, ?, ?)
            """,
                request.name(),
                request.slug(),
                request.description(),
                request.categoryId(),
                request.brandId(),
                request.status(),
                request.featured()
            );
        }

        repo.one("""
            SELECT id FROM products
            WHERE id = ? FOR UPDATE
        """, id);

        if ("ACTIVE".equals(request.status())) {

            long variants = repo.count("""
                SELECT COUNT(*) FROM product_variants
                WHERE product_id = ? AND active = TRUE
            """, id);

            if (variants == 0) {
                throw badRequest(
                    "Add at least one active variant"
                );
            }
        }

        repo.update("""
            UPDATE products
            SET name = ?, slug = ?, description = ?,
                category_id = ?, brand_id = ?,
                status = ?, featured = ?
            WHERE id = ?
        """,
            request.name(),
            request.slug(),
            request.description(),
            request.categoryId(),
            request.brandId(),
            request.status(),
            request.featured(),
            id
        );

        return id;
    }

    @Transactional
    public void archiveProduct(long id) {

        repo.one("""
            SELECT id FROM products
            WHERE id = ? FOR UPDATE
        """, id);

        repo.update("""
            UPDATE products
            SET status = 'ARCHIVED'
            WHERE id = ?
        """, id);
    }

    // PRODUCT VARIANTS

    @Transactional
    public long saveVariant(
        long productId,
        Long variantId,
        VariantRequest request
    ) {

        var product = repo.one("""
            SELECT id, status FROM products
            WHERE id = ? FOR UPDATE
        """, productId);

        if (request.sellingPrice()
            .compareTo(request.mrp()) > 0) {

            throw badRequest(
                "Selling price cannot exceed MRP"
            );
        }

        if (variantId == null) {

            long id = repo.insert("""
                INSERT INTO product_variants
                (product_id, sku, size, color,
                 mrp, selling_price, active)
                VALUES (?, ?, ?, ?, ?, ?, ?)
            """,
                productId,
                request.sku(),
                request.size(),
                request.color(),
                request.mrp(),
                request.sellingPrice(),
                request.active()
            );

            repo.insert("""
                INSERT INTO inventory
                (variant_id, low_stock_threshold)
                VALUES (?, ?)
            """, id, request.lowStockThreshold());

            return id;
        }

        repo.one("""
            SELECT id FROM product_variants
            WHERE id = ? AND product_id = ?
        """, variantId, productId);

        if (!request.active()
            && "ACTIVE".equals(product.get("status"))) {

            long others = repo.count("""
                SELECT COUNT(*) FROM product_variants
                WHERE product_id = ?
                AND id <> ? AND active = TRUE
            """, productId, variantId);

            if (others == 0) {
                throw badRequest(
                    "Archive the product before disabling its last variant"
                );
            }
        }

        repo.update("""
            UPDATE product_variants
            SET sku = ?, size = ?, color = ?,
                mrp = ?, selling_price = ?, active = ?
            WHERE id = ? AND product_id = ?
        """,
            request.sku(),
            request.size(),
            request.color(),
            request.mrp(),
            request.sellingPrice(),
            request.active(),
            variantId,
            productId
        );

        repo.update("""
            UPDATE inventory
            SET low_stock_threshold = ?
            WHERE variant_id = ?
        """, request.lowStockThreshold(), variantId);

        return variantId;
    }

    // PAGINATION AND FILTERING

    public Map<String, Object> products(
        String search,
        Long categoryId,
        Long brandId,
        String status,
        int page,
        int size,
        boolean publicOnly
    ) {

        page = Math.max(page, 0);
        size = Math.min(Math.max(size, 1), 100);

        StringBuilder where =
            new StringBuilder(" WHERE 1=1 ");

        List<Object> params = new ArrayList<>();

        if (publicOnly) {

            where.append("""
                AND p.status = 'ACTIVE'
                AND c.active = TRUE
                AND b.active = TRUE
                AND EXISTS (
                    SELECT 1 FROM product_variants v
                    WHERE v.product_id = p.id
                    AND v.active = TRUE
                )
            """);

        } else if (status != null && !status.isBlank()) {

            where.append(" AND p.status = ? ");
            params.add(status);
        }

        if (search != null && !search.isBlank()) {

            where.append("""
                AND (p.name LIKE ? OR p.description LIKE ?)
            """);

            params.add("%" + search.trim() + "%");
            params.add("%" + search.trim() + "%");
        }

        if (categoryId != null) {
            where.append(" AND p.category_id = ? ");
            params.add(categoryId);
        }

        if (brandId != null) {
            where.append(" AND p.brand_id = ? ");
            params.add(brandId);
        }

        String from = """
            FROM products p
            JOIN categories c ON p.category_id = c.id
            JOIN brands b ON p.brand_id = b.id
        """;

        long total = repo.count(
            "SELECT COUNT(*) " + from + where,
            params.toArray()
        );

        params.add(size);
        params.add((long) page * size);

        var content = repo.list("""
            SELECT p.*,
                c.name AS category_name,
                b.name AS brand_name,
                (
                    SELECT MIN(v.selling_price)
                    FROM product_variants v
                    WHERE v.product_id = p.id
                    AND v.active = TRUE
                ) AS price,
                (
                    SELECT image_url FROM product_images i
                    WHERE i.product_id = p.id
                    ORDER BY i.id LIMIT 1
                ) AS image_url
        """ + from + where + """
            ORDER BY p.id DESC
            LIMIT ? OFFSET ?
        """, params.toArray());

        return Map.of(
            "content", content,
            "page", page,
            "size", size,
            "totalElements", total,
            "totalPages", (total + size - 1) / size
        );
    }

    // PRODUCT DETAILS

    public Map<String, Object> details(
        long id,
        boolean publicOnly
    ) {

        String sql = """
            SELECT p.*, c.name AS category_name,
                b.name AS brand_name
            FROM products p
            JOIN categories c ON p.category_id = c.id
            JOIN brands b ON p.brand_id = b.id
            WHERE p.id = ?
        """;

        if (publicOnly) {
            sql += """
                AND p.status = 'ACTIVE'
                AND c.active = TRUE
                AND b.active = TRUE
                AND EXISTS (
                    SELECT 1 FROM product_variants v
                    WHERE v.product_id = p.id
                    AND v.active = TRUE
                )
            """;
        }

        var product = repo.one(sql, id);

        String variantSql = """
            SELECT v.id, v.sku, v.size, v.color,
                v.mrp, v.selling_price, v.active,
                i.quantity - i.reserved_quantity
                    AS available_stock
        """;

        if (!publicOnly) {
            variantSql += """
                , i.quantity, i.reserved_quantity,
                i.low_stock_threshold
            """;
        }

        variantSql += """
            FROM product_variants v
            JOIN inventory i ON i.variant_id = v.id
            WHERE v.product_id = ?
        """;

        if (publicOnly) {
            variantSql += " AND v.active = TRUE ";
        }

        var variants = repo.list(variantSql, id);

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

    private ResponseStatusException badRequest(
        String message
    ) {

        return new ResponseStatusException(
            HttpStatus.BAD_REQUEST,
            message
        );
    }
}