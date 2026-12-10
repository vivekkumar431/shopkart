package com.shopkart.service;

import com.shopkart.repository.CatalogRepository;
import com.shopkart.dto.shopping.ShoppingDtos.*;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.*;

@Service
public class ShoppingService {

    private final CatalogRepository repo;

    public ShoppingService(CatalogRepository repo) {
        this.repo = repo;
    }

    public long userId(String email) {

        return number(repo.one("""
            SELECT id FROM users
            WHERE email = ? AND enabled = TRUE
            """, email), "id");
    }

    public static long number(
        Map<String, Object> row,
        String key
    ) {
        return ((Number) row.get(key)).longValue();
    }

    public static ResponseStatusException bad(
        String message
    ) {
        return new ResponseStatusException(
            HttpStatus.BAD_REQUEST, message
        );
    }

    public static ResponseStatusException conflict(
        String message
    ) {
        return new ResponseStatusException(
            HttpStatus.CONFLICT, message
        );
    }

    public long lockCart(long userId) {

        repo.update("""
            INSERT INTO carts(user_id)
            VALUES (?)
            ON DUPLICATE KEY UPDATE user_id = user_id
            """, userId);

        return number(repo.one("""
            SELECT id FROM carts
            WHERE user_id = ?
            FOR UPDATE
            """, userId), "id");
    }

    private static final String VARIANT_SQL = """
        SELECT v.id AS variant_id,
               v.product_id,
               p.name AS product_name,
               v.sku, v.size, v.color,
               v.selling_price AS unit_price,
               p.gst_rate,
               GREATEST(
                   i.quantity - i.reserved_quantity, 0
               ) AS available_stock,
               (
                   v.active = TRUE
                   AND p.status = 'ACTIVE'
                   AND b.active = TRUE
                   AND c.active = TRUE
               ) AS purchasable,
               (
                   SELECT image_url
                   FROM product_images pi
                   WHERE pi.product_id = p.id
                   ORDER BY pi.id LIMIT 1
               ) AS image_url
        FROM product_variants v
        JOIN products p ON p.id = v.product_id
        JOIN inventory i ON i.variant_id = v.id
        JOIN brands b ON b.id = p.brand_id
        JOIN categories c ON c.id = p.category_id
        """;

    public Map<String, Object> variant(long variantId) {

        return repo.one(
            VARIANT_SQL + " WHERE v.id = ?",
            variantId
        );
    }

    public boolean purchasable(Map<String, Object> row) {

        Object value = row.get("purchasable");

        return Boolean.TRUE.equals(value)
            || (value instanceof Number n
                && n.intValue() == 1);
    }

    public List<Map<String, Object>> cartRows(long cartId) {

        return repo.list("""
            SELECT ci.id AS cart_item_id,
                   ci.quantity,
                   v.*
            FROM cart_items ci
            JOIN (
            """ + VARIANT_SQL + """
            ) v ON v.variant_id = ci.variant_id
            WHERE ci.cart_id = ?
            ORDER BY ci.variant_id
            """, cartId);
    }

    @Transactional
    public List<Map<String, Object>> cart(long userId) {

        return cartRows(lockCart(userId));
    }

    private void validateQuantity(
        Map<String, Object> variant,
        int quantity
    ) {

        if (!purchasable(variant)) {
            throw conflict("Product is unavailable");
        }

        if (quantity < 1 || quantity > 10) {
            throw bad("Quantity must be between 1 and 10");
        }

        if (quantity > number(variant, "available_stock")) {
            throw conflict("Insufficient available stock");
        }
    }

    @Transactional
    public List<Map<String, Object>> add(
        long userId,
        CartRequest request
    ) {

        long cartId = lockCart(userId);

        var existing = repo.list("""
            SELECT quantity FROM cart_items
            WHERE cart_id = ? AND variant_id = ?
            """, cartId, request.variantId());

        int oldQuantity = existing.isEmpty()
            ? 0
            : (int) number(existing.getFirst(), "quantity");

        int quantity = oldQuantity + request.quantity();

        validateQuantity(
            variant(request.variantId()),
            quantity
        );

        repo.update("""
            INSERT INTO cart_items(
                cart_id, variant_id, quantity
            )
            VALUES (?, ?, ?)
            ON DUPLICATE KEY UPDATE quantity = ?
            """,
            cartId,
            request.variantId(),
            quantity,
            quantity
        );

        return cartRows(cartId);
    }

    @Transactional
    public List<Map<String, Object>> update(
        long userId,
        long variantId,
        int quantity
    ) {

        long cartId = lockCart(userId);

        validateQuantity(variant(variantId), quantity);

        repo.update("""
            UPDATE cart_items SET quantity = ?
            WHERE cart_id = ? AND variant_id = ?
            """, quantity, cartId, variantId);

        return cartRows(cartId);
    }

    @Transactional
    public List<Map<String, Object>> remove(
        long userId,
        long variantId
    ) {

        long cartId = lockCart(userId);

        repo.update("""
            DELETE FROM cart_items
            WHERE cart_id = ? AND variant_id = ?
            """, cartId, variantId);

        return cartRows(cartId);
    }

    @Transactional
    public Map<String, Object> merge(
        long userId,
        MergeRequest request
    ) {

        long cartId = lockCart(userId);

        long processed = repo.count("""
            SELECT COUNT(*) FROM cart_merges
            WHERE user_id = ? AND merge_id = ?
            """, userId, request.mergeId());

        if (processed > 0) {
            return Map.of(
                "items", cartRows(cartId),
                "warnings", List.of()
            );
        }

        List<String> warnings = new ArrayList<>();

        for (CartRequest item : request.items()) {

            var rows = repo.list(
                VARIANT_SQL + " WHERE v.id = ?",
                item.variantId()
            );

            if (rows.isEmpty()
                || !purchasable(rows.getFirst())) {

                warnings.add(
                    "Unavailable variant: " + item.variantId()
                );

                continue;
            }

            var current = repo.list("""
                SELECT quantity FROM cart_items
                WHERE cart_id = ? AND variant_id = ?
                """, cartId, item.variantId());

            int oldQuantity = current.isEmpty()
                ? 0
                : (int) number(
                    current.getFirst(), "quantity"
                );

            int requested = oldQuantity + item.quantity();

            int allowed = (int) Math.min(
                10,
                number(rows.getFirst(), "available_stock")
            );

            int quantity = Math.min(requested, allowed);

            if (quantity < requested) {

                warnings.add(
                    "Stock limited for variant "
                    + item.variantId()
                );
            }

            if (quantity <= 0) continue;

            repo.update("""
                INSERT INTO cart_items(
                    cart_id, variant_id, quantity
                )
                VALUES (?, ?, ?)
                ON DUPLICATE KEY UPDATE quantity = ?
                """,
                cartId,
                item.variantId(),
                quantity,
                quantity
            );
        }

        repo.update("""
            INSERT INTO cart_merges(user_id, merge_id)
            VALUES (?, ?)
            """, userId, request.mergeId());

        return Map.of(
            "items", cartRows(cartId),
            "warnings", warnings
        );
    }

    public List<Map<String, Object>> guestCart(
        GuestCartRequest request
    ) {

        Map<Long, Integer> quantities = new LinkedHashMap<>();

        for (CartRequest item : request.items()) {

            quantities.merge(
                item.variantId(),
                item.quantity(),
                (a, b) -> Math.min(10, a + b)
            );
        }

        List<Map<String, Object>> result = new ArrayList<>();

        quantities.forEach((id, quantity) -> {

            var rows = repo.list(
                VARIANT_SQL + " WHERE v.id = ?", id
            );

            if (!rows.isEmpty()) {

                Map<String, Object> row =
                    new LinkedHashMap<>(rows.getFirst());

                row.put("quantity", quantity);

                result.add(row);
            }
        });

        return result;
    }

    private long wishlistId(long userId) {

        repo.update("""
            INSERT INTO wishlists(user_id)
            VALUES (?)
            ON DUPLICATE KEY UPDATE user_id = user_id
            """, userId);

        return number(repo.one("""
            SELECT id FROM wishlists WHERE user_id = ?
            """, userId), "id");
    }

    @Transactional
    public List<Map<String, Object>> wishlist(long userId) {

        return repo.list("""
            SELECT p.id, p.name, p.status,
                (
                    SELECT MIN(selling_price)
                    FROM product_variants v
                    WHERE v.product_id = p.id
                    AND v.active = TRUE
                ) AS price,
                (
                    SELECT image_url FROM product_images i
                    WHERE i.product_id = p.id
                    ORDER BY i.id LIMIT 1
                ) AS image_url
            FROM wishlist_items wi
            JOIN products p ON p.id = wi.product_id
            WHERE wi.wishlist_id = ?
            ORDER BY wi.id DESC
            """, wishlistId(userId));
    }

    @Transactional
    public List<Map<String, Object>> addWishlist(
        long userId,
        long productId
    ) {

        if (repo.count("""
            SELECT COUNT(*) FROM products
            WHERE id = ? AND status = 'ACTIVE'
            """, productId) == 0) {

            throw bad("Product is unavailable");
        }

        repo.update("""
            INSERT INTO wishlist_items(
                wishlist_id, product_id
            )
            VALUES (?, ?)
            ON DUPLICATE KEY UPDATE product_id = product_id
            """, wishlistId(userId), productId);

        return wishlist(userId);
    }

    @Transactional
    public List<Map<String, Object>> removeWishlist(
        long userId,
        long productId
    ) {

        repo.update("""
            DELETE FROM wishlist_items
            WHERE wishlist_id = ? AND product_id = ?
            """, wishlistId(userId), productId);

        return wishlist(userId);
    }

    public List<Map<String, Object>> addresses(long userId) {

        return repo.list("""
            SELECT id, full_name, phone,
                   address_line1, address_line2,
                   city, state, postal_code,
                   country, address_type
            FROM addresses
            WHERE user_id = ?
            ORDER BY id DESC
            """, userId);
    }

    public Map<String, Object> address(
        long userId,
        long addressId
    ) {

        var rows = repo.list("""
            SELECT * FROM addresses
            WHERE id = ? AND user_id = ?
            """, addressId, userId);

        if (rows.isEmpty()) {

            throw new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Address not found"
            );
        }

        return rows.getFirst();
    }

    @Transactional
    public List<Map<String, Object>> saveAddress(
        long userId,
        Long id,
        AddressRequest a
    ) {

        if (id == null) {

            repo.update("""
                INSERT INTO addresses(
                    user_id, full_name, phone,
                    address_line1, address_line2,
                    city, state, postal_code,
                    address_type
                )
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)
                """,
                userId, a.fullName(), a.phone(),
                a.addressLine1(), a.addressLine2(),
                a.city(), a.state(), a.postalCode(),
                a.addressType()
            );

        } else {

            address(userId, id);

            repo.update("""
                UPDATE addresses SET
                    full_name = ?, phone = ?,
                    address_line1 = ?, address_line2 = ?,
                    city = ?, state = ?, postal_code = ?,
                    address_type = ?
                WHERE id = ? AND user_id = ?
                """,
                a.fullName(), a.phone(),
                a.addressLine1(), a.addressLine2(),
                a.city(), a.state(), a.postalCode(),
                a.addressType(), id, userId
            );
        }

        return addresses(userId);
    }

    @Transactional
    public List<Map<String, Object>> deleteAddress(
        long userId,
        long addressId
    ) {

        address(userId, addressId);

        repo.update("""
            DELETE FROM addresses
            WHERE id = ? AND user_id = ?
            """, addressId, userId);

        return addresses(userId);
    }
}