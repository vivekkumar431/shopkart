
package com.shopkart.service;

import com.shopkart.dto.admin.StaffRequest;

import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

@Service
public class AdminManagementService {

    // =====================================================
    // 1. DEPENDENCIES
    // =====================================================

    private final JdbcTemplate jdbc;
    private final PasswordEncoder passwordEncoder;


    // =====================================================
    // 2. CONSTRUCTOR DEPENDENCY INJECTION
    // =====================================================

    public AdminManagementService(
            JdbcTemplate jdbc,
            PasswordEncoder passwordEncoder) {

        this.jdbc = jdbc;
        this.passwordEncoder = passwordEncoder;
    }


    // =====================================================
    // 3. GET CUSTOMER OR STAFF ACCOUNTS
    // =====================================================

    public Map<String, Object> accounts(
            String role,
            String search,
            int page,
            int size) {

        page = Math.max(0, page);
        size = Math.max(1, Math.min(size, 100));

        String keyword = "%"
                + (search == null ? "" : search.trim())
                + "%";

        String condition = """
                FROM users u

                JOIN user_roles ur
                    ON ur.user_id = u.id

                JOIN roles r
                    ON r.id = ur.role_id

                WHERE r.name = ?

                AND (
                    u.full_name LIKE ?
                    OR u.email LIKE ?
                )
                """;

        Long total = jdbc.queryForObject(
                "SELECT COUNT(*) " + condition,
                Long.class,
                role,
                keyword,
                keyword
        );

        long totalElements = total == null ? 0 : total;

        var content = jdbc.queryForList("""
                SELECT
                    u.id,
                    u.full_name,
                    u.email,
                    u.phone,
                    u.enabled,
                    u.email_verified,
                    u.created_at
                """ + condition + """
                ORDER BY u.id DESC
                LIMIT ? OFFSET ?
                """,
                role,
                keyword,
                keyword,
                size,
                (long) page * size
        );

        return Map.of(
                "content", content,
                "page", page,
                "size", size,
                "totalElements", totalElements,
                "totalPages",
                (long) Math.ceil(
                        (double) totalElements / size
                )
        );
    }


    // =====================================================
    // 4. GET CUSTOMER DETAILS
    // =====================================================

    public Map<String, Object> customerDetails(long id) {

        requireRole(id, "ROLE_CUSTOMER");

        return jdbc.queryForMap("""
                SELECT
                    id,
                    full_name,
                    email,
                    phone,
                    enabled,
                    email_verified,
                    created_at

                FROM users

                WHERE id = ?
                """, id);
    }


    // =====================================================
    // 5. CREATE STAFF ACCOUNT
    // =====================================================

    @Transactional
    public void createStaff(StaffRequest request) {

        String email = request.email()
                .trim()
                .toLowerCase(Locale.ROOT);


        // BCrypt password length validation

        if (request.password()
                .getBytes(StandardCharsets.UTF_8)
                .length > 72) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Password exceeds 72 bytes"
            );
        }


        // Create staff user

        jdbc.update("""
                INSERT INTO users (
                    full_name,
                    email,
                    password,
                    phone,
                    enabled,
                    email_verified
                )
                VALUES (?, ?, ?, ?, TRUE, FALSE)
                """,
                request.fullName().trim(),
                email,
                passwordEncoder.encode(
                        request.password()
                ),
                request.phone()
        );


        // Assign STAFF role

        int assigned = jdbc.update("""
                INSERT INTO user_roles (
                    user_id,
                    role_id
                )

                SELECT
                    u.id,
                    r.id

                FROM users u

                CROSS JOIN roles r

                WHERE u.email = ?

                AND r.name = 'ROLE_STAFF'
                """, email);

        if (assigned != 1) {

            throw new ResponseStatusException(
                    HttpStatus.INTERNAL_SERVER_ERROR,
                    "Unable to assign staff role"
            );
        }
    }


    // =====================================================
    // 6. ENABLE OR DISABLE ACCOUNT
    // =====================================================

    @Transactional
    public void updateStatus(
            long id,
            String role,
            boolean enabled) {

        requireRole(id, role);


        // Update account status and token version

        jdbc.update("""
                UPDATE users

                SET
                    enabled = ?,
                    token_version = token_version + 1

                WHERE id = ?
                """,
                enabled,
                id
        );


        // Revoke existing refresh tokens

        jdbc.update("""
                UPDATE refresh_tokens

                SET revoked = TRUE

                WHERE user_id = ?
                """, id);
    }


    // =====================================================
    // 7. VALIDATE ACCOUNT ROLE
    // =====================================================

    private void requireRole(long id, String role) {

        Long count = jdbc.queryForObject("""
                SELECT COUNT(*)

                FROM user_roles ur

                JOIN roles r
                    ON r.id = ur.role_id

                WHERE ur.user_id = ?

                AND r.name = ?

                AND NOT EXISTS (

                    SELECT 1

                    FROM user_roles x

                    JOIN roles y
                        ON y.id = x.role_id

                    WHERE x.user_id = ur.user_id

                    AND y.name = 'ROLE_ADMIN'
                )
                """,
                Long.class,
                id,
                role
        );

        if (count == null || count == 0) {

            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Account not found"
            );
        }
    }


    // =====================================================
    // 8. GET ALL ROLES
    // =====================================================

    public List<Map<String, Object>> roles() {

        return jdbc.queryForList("""
                SELECT
                    id,
                    name

                FROM roles

                ORDER BY name
                """);
    }


    // =====================================================
    // 9. GET ALL AVAILABLE PERMISSIONS
    // =====================================================

    public List<String> allPermissions() {

        return jdbc.queryForList("""
                SELECT name

                FROM permissions

                ORDER BY name
                """, String.class);
    }


    // =====================================================
    // 10. GET PERMISSIONS BY ROLE
    // =====================================================

    public List<String> rolePermissions(String role) {

        return jdbc.queryForList("""
                SELECT p.name

                FROM permissions p

                JOIN role_permissions rp
                    ON rp.permission_id = p.id

                JOIN roles r
                    ON r.id = rp.role_id

                WHERE r.name = ?

                ORDER BY p.name
                """,
                String.class,
                role
        );
    }


    // =====================================================
    // 11. UPDATE STAFF PERMISSIONS
    // =====================================================

    @Transactional
    public void updateStaffPermissions(
            List<String> permissions) {

        if (permissions == null) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Permissions are required"
            );
        }

        Set<String> allowed =
                new HashSet<>(allPermissions());


        // Prevent staff privilege escalation

        allowed.remove("ROLE_MANAGE");
        allowed.remove("STAFF_MANAGE");

        Set<String> requested =
                new HashSet<>(permissions);


        // Validate requested permissions

        if (!allowed.containsAll(requested)) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid or restricted permission"
            );
        }


        // Lock staff role during permission update

        Long roleId = jdbc.queryForObject("""
                SELECT id

                FROM roles

                WHERE name = 'ROLE_STAFF'

                FOR UPDATE
                """, Long.class);


        // Delete previous permissions

        jdbc.update("""
                DELETE FROM role_permissions

                WHERE role_id = ?
                """, roleId);


        // Insert selected permissions

        for (String permission : requested) {

            jdbc.update("""
                    INSERT INTO role_permissions (
                        role_id,
                        permission_id
                    )

                    SELECT ?, id

                    FROM permissions

                    WHERE name = ?
                    """,
                    roleId,
                    permission
            );
        }
    }


    // =====================================================
    // 12. GET STORE SETTINGS
    // =====================================================

    public List<Map<String, Object>> settings() {

        return jdbc.queryForList("""
                SELECT
                    setting_key,
                    setting_value

                FROM store_settings

                ORDER BY setting_key
                """);
    }


    // =====================================================
    // 13. UPDATE STORE SETTINGS
    // =====================================================

    @Transactional
    public void updateSettings(
            Map<String, String> values) {

        if (values == null) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Settings are required"
            );
        }


        // Allowed store setting keys

        Set<String> allowed = Set.of(
                "store_name",
                "store_email",
                "store_phone",
                "store_address",
                "gst_number",
                "free_shipping_minimum",
                "shipping_charge",
                "return_window_days",
                "maintenance_mode"
        );


        values.forEach((key, value) -> {

            // Validate setting key and value

            if (!allowed.contains(key)
                    || value == null
                    || value.length() > 500) {

                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Invalid setting: " + key
                );
            }


            // Validate monetary settings

            if (Set.of(
                    "shipping_charge",
                    "free_shipping_minimum"
            ).contains(key)) {

                try {

                    BigDecimal amount =
                            new BigDecimal(value);

                    if (amount.signum() < 0) {

                        throw new IllegalArgumentException();
                    }

                } catch (IllegalArgumentException ex) {

                    throw new ResponseStatusException(
                            HttpStatus.BAD_REQUEST,
                            "Invalid monetary setting"
                    );
                }
            }


            // Validate return window

            if ("return_window_days".equals(key)) {

                try {

                    int days = Integer.parseInt(value);

                    if (days < 0 || days > 365) {

                        throw new IllegalArgumentException();
                    }

                } catch (IllegalArgumentException ex) {

                    throw new ResponseStatusException(
                            HttpStatus.BAD_REQUEST,
                            "Invalid return window"
                    );
                }
            }


            // Validate maintenance mode

            if ("maintenance_mode".equals(key)
                    && !Set.of("true", "false")
                            .contains(value)) {

                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Invalid maintenance mode"
                );
            }


            // Insert or update store setting

            jdbc.update("""
                    INSERT INTO store_settings (
                        setting_key,
                        setting_value
                    )

                    VALUES (?, ?)

                    ON DUPLICATE KEY UPDATE
                        setting_value = ?
                    """,
                    key,
                    value,
                    value
            );
        });
    }
}
