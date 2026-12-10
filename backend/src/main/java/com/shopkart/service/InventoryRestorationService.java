package com.shopkart.service;

import com.shopkart.repository.CatalogRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.*;

@Service
public class InventoryRestorationService {
    private final CatalogRepository repo;

    public InventoryRestorationService(
            CatalogRepository repo) {
        this.repo = repo;
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void restore(
            String sourceKey,
            long orderItemId,
            long variantId,
            int quantity,
            String actor) {
        var inventory = repo.one("""
                SELECT id, quantity
                FROM inventory
                WHERE variant_id = ?
                FOR UPDATE
                """, variantId);
        long exists = repo.count("""
                SELECT COUNT(*)
                FROM inventory_restorationsWHERE source_key = ?
                """, sourceKey);
        if (exists > 0) {
            return;
        }
        long previous = ShoppingService.number(
                inventory, "quantity");
        long next = previous + quantity;
        if (quantity <= 0 ||
                next > Integer.MAX_VALUE) {
            throw new IllegalStateException(
                    "Invalid restoration quantity");
        }
        repo.update("""
                INSERT INTO inventory_restorations(
                source_key,
                order_item_id,
                variant_id,
                quantity
                )
                VALUES (?, ?, ?, ?)
                """,
                sourceKey,
                orderItemId,
                variantId,
                quantity);
        repo.update("""
                UPDATE inventory
                SET quantity = ?
                WHERE variant_id = ?""", next, variantId);
        repo.update("""
                INSERT INTO inventory_transactions(
                inventory_id,
                transaction_type,
                quantity,
                previous_stock,
                new_stock,
                reason,
                performed_by
                )
                VALUES (?, 'IN', ?, ?, ?, ?, ?)
                """,
                inventory.get("id"),
                quantity,
                previous,
                next,
                sourceKey,
                actor);
    }
}
