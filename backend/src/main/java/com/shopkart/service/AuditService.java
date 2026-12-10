
package com.shopkart.service;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;

@Service
public class AuditService {

    // =====================================================
    // 1. DEPENDENCY
    // =====================================================

    private final JdbcTemplate jdbc;


    // =====================================================
    // 2. CONSTRUCTOR DEPENDENCY INJECTION
    // =====================================================

    public AuditService(JdbcTemplate jdbc) {

        this.jdbc = jdbc;
    }


    // =====================================================
    // 3. RECORD ADMIN AUDIT ACTIVITY
    // =====================================================

    public void record(
            String actor,
            String action,
            String resource,
            String description,
            String ip) {

        jdbc.update("""
                INSERT INTO audit_logs (
                    actor_email,
                    action,
                    resource_type,
                    description,
                    ip_address
                )
                VALUES (?, ?, ?, ?, ?)
                """,
                actor,
                action,
                resource,
                description,
                ip
        );
    }


    // =====================================================
    // 4. FETCH AUDIT LOGS WITH PAGINATION
    // =====================================================

    public Map<String, Object> logs(int page, int size) {

        // Validate pagination parameters

        page = Math.max(0, page);

        size = Math.max(1, Math.min(size, 100));


        // Count total audit records

        Long count = jdbc.queryForObject(
                "SELECT COUNT(*) FROM audit_logs",
                Long.class
        );

        long total = count != null ? count : 0L;


        // Calculate pagination offset

        long offset = (long) page * size;


        // Fetch audit records

        List<Map<String, Object>> content =
                jdbc.queryForList("""
                        SELECT
                            id,
                            actor_email,
                            action,
                            resource_type,
                            resource_id,
                            description,
                            ip_address,
                            created_at
                        FROM audit_logs
                        ORDER BY id DESC
                        LIMIT ? OFFSET ?
                        """,
                        size,
                        offset
                );


        // Calculate total pages

        long totalPages =
                total / size + (total % size == 0 ? 0 : 1);


        // Return paginated response

        return Map.of(
                "content", content,
                "page", page,
                "size", size,
                "totalElements", total,
                "totalPages", totalPages
        );
    }
}
