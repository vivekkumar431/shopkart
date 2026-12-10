
package com.shopkart.service;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;

@Service
public class AdminDashboardService {

    // =====================================================
    // 1. DEPENDENCY
    // =====================================================

    private final JdbcTemplate jdbc;


    // =====================================================
    // 2. CONSTRUCTOR DEPENDENCY INJECTION
    // =====================================================

    public AdminDashboardService(JdbcTemplate jdbc) {

        this.jdbc = jdbc;
    }


    // =====================================================
    // 3. ADMIN DASHBOARD
    // =====================================================

    public Map<String, Object> dashboard(int days) {

        // Validate date range

        days = Math.max(1, Math.min(days, 365));

        LocalDateTime from =
                LocalDateTime.now().minusDays(days);

        Map<String, Object> result =
                new LinkedHashMap<>();


        // =================================================
        // 4. ORDER AND REVENUE SUMMARY
        // =================================================

        result.put("summary", jdbc.queryForMap("""
                SELECT
                    COUNT(*) AS total_orders,

                    COALESCE(SUM(
                        CASE
                            WHEN order_status = 'DELIVERED'
                            THEN total_amount
                                - COALESCE(refunded_amount, 0)
                            ELSE 0
                        END
                    ), 0) AS net_delivered_sales,

                    COALESCE(
                        SUM(refunded_amount), 0
                    ) AS total_refunds,

                    COALESCE(SUM(
                        CASE
                            WHEN order_status = 'DELIVERED'
                            THEN 1
                            ELSE 0
                        END
                    ), 0) AS delivered_orders

                FROM orders
                WHERE created_at >= ?
                """, from));


        // =================================================
        // 5. TOTAL CUSTOMERS
        // =================================================

        result.put("totalCustomers",
                jdbc.queryForObject("""
                        SELECT COUNT(DISTINCT u.id)
                        FROM users u

                        JOIN user_roles ur
                            ON ur.user_id = u.id

                        JOIN roles r
                            ON r.id = ur.role_id

                        WHERE r.name = 'ROLE_CUSTOMER'
                        """, Long.class));


        // =================================================
        // 6. TOTAL ACTIVE PRODUCTS
        // =================================================

        result.put("totalProducts",
                jdbc.queryForObject("""
                        SELECT COUNT(*)
                        FROM products
                        WHERE status = 'ACTIVE'
                        """, Long.class));


        // =================================================
        // 7. LOW STOCK COUNT
        // =================================================

        result.put("lowStockCount",
                jdbc.queryForObject("""
                        SELECT COUNT(*)

                        FROM inventory i

                        JOIN product_variants v
                            ON v.id = i.variant_id

                        JOIN products p
                            ON p.id = v.product_id

                        WHERE
                            i.quantity - i.reserved_quantity
                            <= i.low_stock_threshold

                        AND v.active = TRUE

                        AND p.status = 'ACTIVE'
                        """, Long.class));


        // =================================================
        // 8. DAILY SALES ANALYTICS
        // =================================================

        result.put("sales", jdbc.queryForList("""
                SELECT
                    DATE(created_at) AS date,

                    COALESCE(SUM(
                        total_amount
                        - COALESCE(refunded_amount, 0)
                    ), 0) AS revenue,

                    COUNT(*) AS orders

                FROM orders

                WHERE created_at >= ?

                AND order_status = 'DELIVERED'

                GROUP BY DATE(created_at)

                ORDER BY DATE(created_at)
                """, from));


        // =================================================
        // 9. ORDER STATUS DISTRIBUTION
        // =================================================

        result.put("orderStatus", jdbc.queryForList("""
                SELECT
                    order_status AS name,
                    COUNT(*) AS value

                FROM orders

                WHERE created_at >= ?

                GROUP BY order_status
                """, from));


        // =================================================
        // 10. RECENT ORDERS
        // =================================================

        result.put("recentOrders", jdbc.queryForList("""
                SELECT
                    o.id,
                    u.full_name AS customer,
                    o.total_amount,
                    o.order_status AS status,
                    o.created_at

                FROM orders o

                JOIN users u
                    ON u.id = o.user_id

                ORDER BY o.id DESC

                LIMIT 10
                """));


        // =================================================
        // 11. LOW STOCK PRODUCTS
        // =================================================

        result.put("lowStock", jdbc.queryForList("""
                SELECT
                    v.id AS variant_id,
                    p.name AS product_name,
                    v.sku,

                    i.quantity - i.reserved_quantity
                        AS available_stock,

                    i.low_stock_threshold

                FROM inventory i

                JOIN product_variants v
                    ON v.id = i.variant_id

                JOIN products p
                    ON p.id = v.product_id

                WHERE
                    i.quantity - i.reserved_quantity
                    <= i.low_stock_threshold

                AND v.active = TRUE

                AND p.status = 'ACTIVE'

                ORDER BY available_stock ASC

                LIMIT 10
                """));


        // =================================================
        // 12. RETURN DASHBOARD RESPONSE
        // =================================================

        return result;
    }
}
