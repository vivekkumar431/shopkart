
package com.shopkart.service;

import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;

@Service
public class ReportService {

    private final JdbcTemplate jdbc;

    // =====================================================
    // 1. CONSTRUCTOR
    // =====================================================

    public ReportService(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }


    // =====================================================
    // 2. DATE RANGE VALIDATION
    // =====================================================

    private void validateDates(
            LocalDate from,
            LocalDate to
    ) {

        if (from == null
                || to == null
                || from.isAfter(to)
                || ChronoUnit.DAYS.between(from, to) > 365) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid report date range"
            );
        }
    }


    // =====================================================
    // 3. SALES AND REVENUE SUMMARY
    // =====================================================

    public Map<String, Object> summary(
            LocalDate from,
            LocalDate to
    ) {

        validateDates(from, to);

        return jdbc.queryForMap("""
                SELECT
                    COUNT(*) AS total_orders,

                    COALESCE(SUM(
                        CASE
                            WHEN order_status = 'DELIVERED'
                            THEN total_amount
                            ELSE 0
                        END
                    ), 0) AS gross_sales,

                    COALESCE(SUM(
                        CASE
                            WHEN order_status = 'DELIVERED'
                            THEN COALESCE(refunded_amount, 0)
                            ELSE 0
                        END
                    ), 0) AS refunds,

                    COALESCE(SUM(
                        CASE
                            WHEN order_status = 'DELIVERED'
                            THEN total_amount
                                 - COALESCE(refunded_amount, 0)
                            ELSE 0
                        END
                    ), 0) AS net_sales

                FROM orders

                WHERE created_at >= ?
                  AND created_at < ?
                """,
                from.atStartOfDay(),
                to.plusDays(1).atStartOfDay()
        );
    }


    // =====================================================
    // 4. DATE-WISE SALES REPORT
    // =====================================================

    public List<Map<String, Object>> sales(
            LocalDate from,
            LocalDate to
    ) {

        validateDates(from, to);

        return jdbc.queryForList("""
                SELECT
                    DATE(created_at) AS date,

                    COUNT(*) AS orders,

                    COALESCE(
                        SUM(total_amount), 0
                    ) AS gross_sales,

                    COALESCE(
                        SUM(refunded_amount), 0
                    ) AS refunds,

                    COALESCE(
                        SUM(
                            total_amount
                            - COALESCE(refunded_amount, 0)
                        ), 0
                    ) AS net_sales

                FROM orders

                WHERE order_status = 'DELIVERED'
                  AND created_at >= ?
                  AND created_at < ?

                GROUP BY DATE(created_at)

                ORDER BY DATE(created_at)
                """,
                from.atStartOfDay(),
                to.plusDays(1).atStartOfDay()
        );
    }


    // =====================================================
    // 5. PRODUCT PERFORMANCE REPORT
    // =====================================================

    public List<Map<String, Object>> products(
            LocalDate from,
            LocalDate to
    ) {

        validateDates(from, to);

        return jdbc.queryForList("""
                SELECT
                    p.id AS product_id,

                    p.name AS product_name,

                    COALESCE(
                        SUM(oi.quantity), 0
                    ) AS units_sold,

                    COALESCE(
                        SUM(oi.quantity * oi.unit_price), 0
                    ) AS gross_product_value

                FROM order_items oi

                JOIN product_variants pv
                    ON pv.id = oi.variant_id

                JOIN products p
                    ON p.id = pv.product_id

                JOIN orders o
                    ON o.id = oi.order_id

                WHERE o.order_status = 'DELIVERED'
                  AND o.created_at >= ?
                  AND o.created_at < ?

                GROUP BY
                    p.id,
                    p.name

                ORDER BY units_sold DESC

                LIMIT 10000
                """,
                from.atStartOfDay(),
                to.plusDays(1).atStartOfDay()
        );
    }


    // =====================================================
    // 6. CUSTOMER PERFORMANCE REPORT
    // =====================================================

    public List<Map<String, Object>> customers(
            LocalDate from,
            LocalDate to
    ) {

        validateDates(from, to);

        return jdbc.queryForList("""
                SELECT
                    u.id AS customer_id,

                    u.full_name AS customer_name,

                    COUNT(o.id) AS total_orders,

                    COALESCE(
                        SUM(
                            o.total_amount
                            - COALESCE(o.refunded_amount, 0)
                        ), 0
                    ) AS total_spending

                FROM users u

                JOIN orders o
                    ON o.user_id = u.id

                WHERE o.order_status = 'DELIVERED'
                  AND o.created_at >= ?
                  AND o.created_at < ?

                GROUP BY
                    u.id,
                    u.full_name

                ORDER BY total_spending DESC

                LIMIT 10000
                """,
                from.atStartOfDay(),
                to.plusDays(1).atStartOfDay()
        );
    }


    // =====================================================
    // 7. ORDER STATUS REPORT
    // =====================================================

    public List<Map<String, Object>> orderStatus(
            LocalDate from,
            LocalDate to
    ) {

        validateDates(from, to);

        return jdbc.queryForList("""
                SELECT
                    order_status AS status,

                    COUNT(*) AS total

                FROM orders

                WHERE created_at >= ?
                  AND created_at < ?

                GROUP BY order_status

                ORDER BY total DESC
                """,
                from.atStartOfDay(),
                to.plusDays(1).atStartOfDay()
        );
    }


    // =====================================================
    // 8. GST REPORT
    // =====================================================

    public List<Map<String, Object>> gst(
            LocalDate from,
            LocalDate to
    ) {

        validateDates(from, to);

        return jdbc.queryForList("""
                SELECT
                    hsn_code,

                    gst_rate,

                    place_of_supply,

                    COALESCE(SUM(
                        CASE
                            WHEN document_type = 'CREDIT_NOTE'
                            THEN -taxable_value
                            ELSE taxable_value
                        END
                    ), 0) AS taxable_value,

                    COALESCE(SUM(
                        CASE
                            WHEN document_type = 'CREDIT_NOTE'
                            THEN -cgst
                            ELSE cgst
                        END
                    ), 0) AS cgst,

                    COALESCE(SUM(
                        CASE
                            WHEN document_type = 'CREDIT_NOTE'
                            THEN -sgst
                            ELSE sgst
                        END
                    ), 0) AS sgst,

                    COALESCE(SUM(
                        CASE
                            WHEN document_type = 'CREDIT_NOTE'
                            THEN -igst
                            ELSE igst
                        END
                    ), 0) AS igst

                FROM gst_report_entries

                WHERE document_date BETWEEN ? AND ?

                GROUP BY
                    hsn_code,
                    gst_rate,
                    place_of_supply

                ORDER BY
                    gst_rate,
                    hsn_code,
                    place_of_supply
                """,
                from,
                to
        );
    }

}
