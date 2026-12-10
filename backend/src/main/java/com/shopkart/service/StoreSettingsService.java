
package com.shopkart.service;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Map;

@Service
public class StoreSettingsService {

    private final JdbcTemplate jdbc;

    // =====================================================
    // 1. CONSTRUCTOR DEPENDENCY INJECTION
    // =====================================================

    public StoreSettingsService(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    // =====================================================
    // 2. GET STORE SETTING
    // =====================================================

    public String get(String key, String fallback) {

        List<String> values = jdbc.queryForList("""
                SELECT setting_value
                FROM store_settings
                WHERE setting_key = ?
                """,
                String.class,
                key
        );

        if (values.isEmpty()
                || values.getFirst() == null
                || values.getFirst().isBlank()) {

            return fallback;
        }

        return values.getFirst().trim();
    }

    // =====================================================
    // 3. CALCULATE SHIPPING CHARGE
    // =====================================================

    public BigDecimal shippingCharge(
            BigDecimal discountedSubtotal
    ) {

        if (discountedSubtotal == null
                || discountedSubtotal.signum() < 0) {

            throw new IllegalArgumentException(
                    "Invalid discounted subtotal"
            );
        }

        BigDecimal threshold = decimalSetting(
                "free_shipping_minimum",
                "999.00"
        );

        BigDecimal shipping = decimalSetting(
                "shipping_charge",
                "49.00"
        );

        return discountedSubtotal.compareTo(threshold) >= 0

                ? new BigDecimal("0.00")

                : shipping;
    }

    // =====================================================
    // 4. GET RETURN WINDOW DAYS
    // =====================================================

    public int returnWindowDays() {

        String value = get(
                "return_window_days",
                "7"
        );

        try {

            int days = Integer.parseInt(value);

            if (days < 0 || days > 365) {

                throw new IllegalStateException(
                        "Invalid return window configuration"
                );
            }

            return days;

        } catch (NumberFormatException exception) {

            throw new IllegalStateException(
                    "Invalid return_window_days setting",
                    exception
            );
        }
    }

    // =====================================================
    // 5. CHECK MAINTENANCE MODE
    // =====================================================

    public boolean maintenanceMode() {

        String value = get(
                "maintenance_mode",
                "false"
        );

        if ("true".equalsIgnoreCase(value)) {
            return true;
        }

        if ("false".equalsIgnoreCase(value)) {
            return false;
        }

        throw new IllegalStateException(
                "Invalid maintenance_mode setting"
        );
    }

    // =====================================================
    // 6. GET PUBLIC STORE SETTINGS
    // =====================================================

    public List<Map<String, Object>> publicSettings() {

        return jdbc.queryForList("""
                SELECT
                    setting_key,
                    setting_value
                FROM store_settings
                WHERE setting_key IN (
                    'store_name',
                    'store_email',
                    'store_phone',
                    'shipping_charge',
                    'free_shipping_minimum',
                    'maintenance_mode'
                )
                ORDER BY setting_key
                """);
    }

    // =====================================================
    // 7. VALIDATE DECIMAL SETTINGS
    // =====================================================

    private BigDecimal decimalSetting(
            String key,
            String fallback
    ) {

        String value = get(key, fallback);

        try {

            BigDecimal amount = new BigDecimal(value);

            if (amount.signum() < 0) {

                throw new IllegalStateException(
                        "Negative store setting: " + key
                );
            }

            return amount.setScale(
                    2,
                    RoundingMode.HALF_UP
            );

        } catch (NumberFormatException exception) {

            throw new IllegalStateException(
                    "Invalid decimal store setting: " + key,
                    exception
            );
        }
    }
}
