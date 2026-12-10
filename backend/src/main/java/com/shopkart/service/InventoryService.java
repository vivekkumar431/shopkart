package com.shopkart.service;

import com.shopkart.dto.StockRequest;
import com.shopkart.repository.CatalogRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Map;

@Service
public class InventoryService {

    private final CatalogRepository repo;

    public InventoryService(CatalogRepository repo) {
        this.repo = repo;
    }

    public List<Map<String, Object>> inventory(
        boolean lowStock
    ) {

        String sql = """
            SELECT i.*, p.name AS product_name,
                v.sku, v.size, v.color,
                i.quantity - i.reserved_quantity
                    AS available_stock
            FROM inventory i
            JOIN product_variants v
                ON i.variant_id = v.id
            JOIN products p
                ON v.product_id = p.id
        """;

        if (lowStock) {

            sql += """
                WHERE i.quantity - i.reserved_quantity
                    <= i.low_stock_threshold
            """;
        }

        return repo.list(sql + " ORDER BY p.name, v.sku");
    }

    @Transactional
    public Map<String, Object> adjustStock(
        long variantId,
        StockRequest request,
        String performedBy
    ) {

        var inventory = repo.one("""
            SELECT * FROM inventory
            WHERE variant_id = ?
            FOR UPDATE
        """, variantId);

        long inventoryId =
            ((Number) inventory.get("id")).longValue();

        int currentStock =
            ((Number) inventory.get("quantity")).intValue();

        int reserved =
            ((Number) inventory.get("reserved_quantity"))
                .intValue();

        long newStock = "IN".equals(request.type())
            ? (long) currentStock + request.quantity()
            : (long) currentStock - request.quantity();

        if (newStock < reserved
            || newStock > Integer.MAX_VALUE) {

            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Invalid stock adjustment or insufficient available stock"
            );
        }

        repo.update("""
            UPDATE inventory
            SET quantity = ?
            WHERE id = ?
        """, newStock, inventoryId);

        repo.insert("""
            INSERT INTO inventory_transactions
            (inventory_id, transaction_type, quantity,
             previous_stock, new_stock, reason, performed_by)
            VALUES (?, ?, ?, ?, ?, ?, ?)
        """,
            inventoryId,
            request.type(),
            request.quantity(),
            currentStock,
            newStock,
            request.reason(),
            performedBy
        );

        return Map.of(
            "message", "Stock updated successfully",
            "previousStock", currentStock,
            "newStock", newStock,
            "availableStock", newStock - reserved
        );
    }

    public List<Map<String, Object>> history(
        long variantId
    ) {

        return repo.list("""
            SELECT t.*
            FROM inventory_transactions t
            JOIN inventory i
                ON t.inventory_id = i.id
            WHERE i.variant_id = ?
            ORDER BY t.id DESC
            LIMIT 100
        """, variantId);
    }
}