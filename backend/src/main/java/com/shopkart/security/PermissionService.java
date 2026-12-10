
package com.shopkart.security;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.Authentication;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.stereotype.Service;

import java.util.List;

@Service("permissionService")
public class PermissionService {

    private final JdbcTemplate jdbc;

    public PermissionService(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public List<String> permissions(String email) {

        if (email == null || email.isBlank()) {
            return List.of();
        }

        return jdbc.queryForList("""
                SELECT DISTINCT p.name
                FROM permissions p
                JOIN role_permissions rp
                    ON rp.permission_id = p.id
                JOIN user_roles ur
                    ON ur.role_id = rp.role_id
                JOIN users u
                    ON u.id = ur.user_id
                WHERE u.email = ?
                AND u.enabled = TRUE
                ORDER BY p.name
                """, String.class, email);
    }

    public boolean has(
            Authentication authentication,
            String permission) {

        if (authentication == null
                || !authentication.isAuthenticated()
                || authentication instanceof AnonymousAuthenticationToken) {

            return false;
        }

        if (permission == null || permission.isBlank()) {
            return false;
        }

        return permissions(authentication.getName())
                .contains(permission);
    }
}
