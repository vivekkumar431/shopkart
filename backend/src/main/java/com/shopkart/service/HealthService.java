
package com.shopkart.service;

import com.shopkart.dto.HealthResponse;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.dao.DataAccessException;

@Service
public class HealthService {

    private final JdbcTemplate jdbcTemplate;

    public HealthService(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public HealthResponse checkHealth() {

        try {

            String storeName = jdbcTemplate.queryForObject(
                """
                SELECT setting_value
                FROM store_settings
                WHERE setting_key = 'store_name'
                """,
                String.class
            );

            return new HealthResponse(
                storeName,
                "UP",
                "CONNECTED",
                "ShopKart backend is running successfully"
            );

        } catch (DataAccessException exception) {

            return new HealthResponse(
                "ShopKart",
                "DEGRADED",
                "UNAVAILABLE",
                "Database connection is unavailable"
            );
        }
    }
}
