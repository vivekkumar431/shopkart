package com.shopkart;

import com.shopkart.service.StoreSettingsService;

import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;

import java.math.BigDecimal;
import java.util.List;

import static org.mockito.Mockito.*;
import static org.junit.jupiter.api.Assertions.*;

class StoreSettingsServiceTest {

    @Test
    void shippingIsFreeAtThreshold() {

        JdbcTemplate jdbc = mock(JdbcTemplate.class);

        when(jdbc.queryForList(
                anyString(),
                eq(String.class),
                eq("free_shipping_minimum")
        )).thenReturn(List.of("999"));

        when(jdbc.queryForList(
                anyString(),
                eq(String.class),
                eq("shipping_charge")
        )).thenReturn(List.of("49"));

        StoreSettingsService service =
                new StoreSettingsService(jdbc);

        assertEquals(
                0,
                service.shippingCharge(
                        new BigDecimal("999")
                ).compareTo(BigDecimal.ZERO)
        );

        assertEquals(
                0,
                service.shippingCharge(
                        new BigDecimal("850")
                ).compareTo(new BigDecimal("49"))
        );
    }
}