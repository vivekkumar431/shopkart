package com.shopkart.service;

import com.shopkart.repository.CatalogRepository;
import com.shopkart.dto.shopping.ShoppingDtos.CheckoutRequest;

import com.fasterxml.jackson.databind.ObjectMapper;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.sql.Timestamp;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.*;


@Service
public class CheckoutService {

    private final CatalogRepository repo;
    private final ShoppingService shopping;
    private final PricingService pricing;
    private final ObjectMapper mapper;
    

    public CheckoutService(
        CatalogRepository repo,
        ShoppingService shopping,
        PricingService pricing,
        ObjectMapper mapper
    ) {

        this.repo = repo;
        this.shopping = shopping;
        this.pricing = pricing;
        this.mapper = mapper;
    }

    private void validate(
        List<Map<String, Object>> rows
    ) {

        for (var row : rows) {

            if (!shopping.purchasable(row)) {

                throw ShoppingService.conflict(
                    "Product unavailable: "
                    + row.get("product_name")
                );
            }

            if (ShoppingService.number(row, "quantity")
                > ShoppingService.number(
                    row, "available_stock"
                )) {

                throw ShoppingService.conflict(
                    "Insufficient stock: "
                    + row.get("product_name")
                );
            }
        }
    }

    @Transactional
    public PricingService.Quote quote(
        long userId,
        CheckoutRequest request
    ) {

        shopping.address(
            userId, request.shippingAddressId()
        );

        shopping.address(
            userId, request.billingAddressId()
        );

        long cartId = shopping.lockCart(userId);

        var rows = shopping.cartRows(cartId);

        validate(rows);

        return pricing.calculate(
            rows, request.couponCode()
        );
    }

    private String json(Object value) {

        try {
            return mapper.writeValueAsString(value);
        } catch (Exception e) {
            throw new IllegalStateException(
                "Unable to serialize checkout data", e
            );
        }
    }

    @Transactional
    public Map<String, Object> reserve(
        long userId,
        CheckoutRequest request
    ) {

        long cartId = shopping.lockCart(userId);

        var existing = repo.list("""
            SELECT id FROM checkout_sessions
            WHERE user_id = ?
            AND status = 'RESERVED'
            ORDER BY id
            """, userId);

        for (var session : existing) {

            releaseLocked(
                userId,
                session.get("id").toString(),
                "CANCELLED"
            );
        }

        var shipping = shopping.address(
            userId, request.shippingAddressId()
        );

        var billing = shopping.address(
            userId, request.billingAddressId()
        );

        var rows = shopping.cartRows(cartId);

        if (rows.isEmpty()) {
            throw ShoppingService.bad("Cart is empty");
        }

        // Lock product and inventory rows in stable order.

        for (var row : rows) {

            long variantId = ShoppingService.number(
                row, "variant_id"
            );

            repo.one("""
                SELECT id FROM product_variants
                WHERE id = ? FOR UPDATE
                """, variantId);

            repo.one("""
                SELECT variant_id FROM inventory
                WHERE variant_id = ? FOR UPDATE
                """, variantId);
        }

        // Current locking reads avoid stale stock snapshots.

        List<Map<String, Object>> lockedRows =
            new ArrayList<>();

        for (var row : rows) {

            long variantId = ShoppingService.number(
                row, "variant_id"
            );

            var current = repo.one("""
                SELECT v.id AS variant_id,
                       p.name AS product_name,
                       v.sku,
                       v.selling_price AS unit_price,
                       p.gst_rate,
                       i.quantity - i.reserved_quantity
                           AS available_stock,
                       (
                           v.active = TRUE
                           AND p.status = 'ACTIVE'
                           AND b.active = TRUE
                           AND c.active = TRUE
                       ) AS purchasable
                FROM product_variants v
                JOIN products p ON p.id = v.product_id
                JOIN inventory i ON i.variant_id = v.id
                JOIN brands b ON b.id = p.brand_id
                JOIN categories c ON c.id = p.category_id
                WHERE v.id = ?
                FOR UPDATE
                """, variantId);

            Map<String, Object> item =
                new LinkedHashMap<>(current);

            item.put("quantity", row.get("quantity"));

            lockedRows.add(item);
        }

        validate(lockedRows);

        var quote = pricing.calculate(
            lockedRows, request.couponCode()
        );

        String checkoutId = UUID.randomUUID().toString();

        Instant expiry = Instant.now()
            .plus(15, ChronoUnit.MINUTES);

        repo.update("""
            INSERT INTO checkout_sessions(
                id, user_id,
                shipping_address_json,
                billing_address_json,
                coupon_code, subtotal, discount,
                gst_amount, shipping_charge,
                total_amount, expires_at
            )
            VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
            """,
            checkoutId, userId,
            json(shipping), json(billing),
            quote.couponCode(),
            quote.subtotal(), quote.discount(),
            quote.gstAmount(), quote.shippingCharge(),
            quote.totalAmount(), Timestamp.from(expiry)
        );

        for (var line : quote.items()) {

            repo.update("""
                UPDATE inventory
                SET reserved_quantity =
                    reserved_quantity + ?
                WHERE variant_id = ?
                AND quantity - reserved_quantity >= ?
                """,
                line.quantity(),
                line.variantId(),
                line.quantity()
            );

            repo.update("""
                INSERT INTO checkout_items(
                    checkout_id, variant_id,
                    product_name, sku, quantity,
                    unit_price, discount_amount,
                    gst_rate, gst_amount, line_total
                )
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                """,
                checkoutId, line.variantId(),
                line.productName(), line.sku(),
                line.quantity(), line.unitPrice(),
                line.discount(), line.gstRate(),
                line.gstAmount(), line.lineTotal()
            );

            repo.update("""
                INSERT INTO inventory_reservations(
                    checkout_id, variant_id,
                    quantity, expires_at
                )
                VALUES (?, ?, ?, ?)
                """,
                checkoutId, line.variantId(),
                line.quantity(), Timestamp.from(expiry)
            );
        }

        return Map.of(
            "checkoutId", checkoutId,
            "status", "RESERVED",
            "expiresAt", expiry.toString(),
            "quote", quote
        );
    }

    @Transactional
    public void cancel(
        long userId,
        String checkoutId
    ) {

        shopping.lockCart(userId);

        releaseLocked(
            userId, checkoutId, "CANCELLED"
        );
    }

    @Transactional
    public void expire(
        long userId,
        String checkoutId
    ) {

        shopping.lockCart(userId);

        releaseLocked(
            userId, checkoutId, "EXPIRED"
        );
    }

    private void releaseLocked(
        long userId,
        String checkoutId,
        String status
    ) {

        var sessions = repo.list("""
            SELECT *,
                expires_at <= CURRENT_TIMESTAMP AS expired
            FROM checkout_sessions
            WHERE id = ? AND user_id = ?
            FOR UPDATE
            """, checkoutId, userId);

        if (sessions.isEmpty()) {

            throw new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Checkout session not found"
            );
        }

        var session = sessions.getFirst();

        if (!"RESERVED".equals(session.get("status"))) {
            return;
        }

        if ("EXPIRED".equals(status)) {

            Object expired = session.get("expired");

            boolean isExpired =
                Boolean.TRUE.equals(expired)
                || (expired instanceof Number n
                    && n.intValue() == 1);

            if (!isExpired) return;
        }

        var reservations = repo.list("""
            SELECT * FROM inventory_reservations
            WHERE checkout_id = ?
            AND status = 'ACTIVE'
            ORDER BY variant_id
            FOR UPDATE
            """, checkoutId);

        for (var reservation : reservations) {

            long variantId = ShoppingService.number(
                reservation, "variant_id"
            );

            long quantity = ShoppingService.number(
                reservation, "quantity"
            );

            repo.one("""
                SELECT variant_id FROM inventory
                WHERE variant_id = ? FOR UPDATE
                """, variantId);

            repo.update("""
                UPDATE inventory
                SET reserved_quantity =
                    reserved_quantity - ?
                WHERE variant_id = ?
                """, quantity, variantId);

            repo.update("""
                UPDATE inventory_reservations
                SET status = 'RELEASED'
                WHERE id = ?
                """, reservation.get("id"));
        }

        repo.update("""
            UPDATE checkout_sessions SET status = ?
            WHERE id = ?
            """, status, checkoutId);
    }
}