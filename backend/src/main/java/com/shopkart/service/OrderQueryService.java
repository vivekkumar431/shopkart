package com.shopkart.service;

import com.shopkart.repository.CatalogRepository;
import org.springframework.stereotype.Service;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import java.util.*;

@Service
public class OrderQueryService {
    private final CatalogRepository repo;

    public OrderQueryService(CatalogRepository repo) {
        this.repo = repo;
    }

    public Map<String, Object> ownedOrder(
            long userId,
            long orderId) {
        var rows = repo.list("""
                SELECT * FROM orders
                WHERE id = ? AND user_id = ?
                """, orderId, userId);
        if (rows.isEmpty()) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Order not found");
        }
        return rows.getFirst();
    }

    public Map<String, Object> list(
            Long userId,
            String status,
            String search,
            int page,
            int size) {
        page = Math.max(page, 0);
        size = Math.max(1, Math.min(size, 100));
        StringBuilder where = new StringBuilder(" WHERE 1=1 ");
        List<Object> args = new ArrayList<>();
        if (userId != null) {
            where.append(" AND o.user_id = ? ");
            args.add(userId);
        }
        if (status != null && !status.isBlank()) {
            where.append(" AND o.order_status = ? ");
            args.add(status);
        }
        if (search != null && !search.isBlank()) {
            where.append(" AND o.order_number LIKE ? ");
            args.add("%" + search.trim() + "%");
        }
        long total = repo.count(
                "SELECT COUNT(*) FROM orders o " + where,
                args.toArray());
        args.add(size);
        args.add((long) page * size);
        var rows = repo.list("""
                SELECT o.id,
                o.order_number,
                o.order_status,
                o.payment_status,
                o.payment_method,
                o.total_amount,
                o.refunded_amount,
                o.created_at,
                (
                SELECT COUNT(*)
                FROM order_items i
                WHERE i.order_id = o.id
                ) AS item_count
                FROM orders o
                """ + where + """
                ORDER BY o.id DESC
                LIMIT ? OFFSET ?
                """, args.toArray());
        return Map.of(
                "content", rows,
                "page", page,
                "size", size,
                "totalElements", total,
                "totalPages",
                (total + size - 1) / size);
    }

    public Map<String, Object> details(
            Long userId,
            long orderId) {
        var order = userId == null
                ? repo.one("""
                        SELECT * FROM orders WHERE id = ?
                        """, orderId)
                : ownedOrder(userId, orderId);
        return Map.of(
                "order", order,
                "items", repo.list("""
                        SELECT i.*,
                        v.size,
                        v.color,
                        (
                        SELECT image_url
                        FROM product_images
                        WHERE product_id = v.product_id
                        ORDER BY id LIMIT 1
                        ) AS image_url
                        FROM order_items i
                        JOIN product_variants v
                        ON v.id = i.variant_id
                        WHERE i.order_id = ?
                        ORDER BY i.id
                        """, orderId),
                "history", repo.list("""
                        SELECT new_status, remarks, created_at
                        FROM order_status_history
                        WHERE order_id = ?
                        ORDER BY id
                        """, orderId),
                "shipment", repo.list("""
                        SELECT * FROM shipments
                        WHERE order_id = ?
                        """, orderId),
                "returns", repo.list("""
                        SELECT * FROM returns
                        WHERE order_id = ?
                        ORDER BY id DESC
                        """, orderId),
                "refunds", repo.list("""
                        SELECT id, amount, status,
                        refund_method, created_at,
                        processed_at
                        FROM refunds
                        WHERE order_id = ?
                        ORDER BY id DESC
                        """, orderId));
    }
}
