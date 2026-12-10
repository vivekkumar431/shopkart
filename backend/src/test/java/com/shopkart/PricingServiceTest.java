
package com.shopkart;

import com.shopkart.repository.CatalogRepository;
import com.shopkart.service.PricingService;
import com.shopkart.service.CouponService;
import com.shopkart.service.StoreSettingsService;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class PricingServiceTest {

    private CatalogRepository repository;
    private CouponService coupons;
    private StoreSettingsService storeSettingsService;
    private PricingService service;

    @BeforeEach
    void setUp() {

        repository = mock(CatalogRepository.class);

        coupons = mock(CouponService.class);

        storeSettingsService =
                mock(StoreSettingsService.class);

        service = new PricingService(
                repository,
                coupons,
                storeSettingsService
        );
    }

    @Test
    void calculatesIncludedGst() {

        BigDecimal result = service.includedGst(
                new BigDecimal("1180.00"),
                new BigDecimal("18")
        );

        assertAmount("180.00", result);
    }

    @Test
    void calculatesFreeShipping() {

        // Mock free shipping
        when(storeSettingsService.shippingCharge(
                new BigDecimal("1180.00")
        )).thenReturn(new BigDecimal("0.00"));

        Map<String, Object> row = Map.of(
                "variant_id", 1L,
                "product_name", "Test Product",
                "sku", "TEST-001",
                "unit_price", new BigDecimal("1180.00"),
                "quantity", 1,
                "gst_rate", new BigDecimal("18")
        );

        var quote = service.calculate(
                List.of(row),
                null
        );

        assertNotNull(quote);

        assertAll(
                () -> assertAmount(
                        "1180.00",
                        quote.totalAmount()
                ),

                () -> assertAmount(
                        "0.00",
                        quote.shippingCharge()
                ),

                () -> assertAmount(
                        "180.00",
                        quote.gstAmount()
                )
        );
    }

    @Test
    void appliesShippingCharge() {

        // Mock shipping charge of Rs. 79
        when(storeSettingsService.shippingCharge(
                new BigDecimal("500.00")
        )).thenReturn(new BigDecimal("79.00"));

        Map<String, Object> row = Map.of(
                "variant_id", 1L,
                "product_name", "Test Product",
                "sku", "TEST-002",
                "unit_price", new BigDecimal("500.00"),
                "quantity", 1,
                "gst_rate", new BigDecimal("18")
        );

        var quote = service.calculate(
                List.of(row),
                null
        );

        assertNotNull(quote);

        assertAll(
                () -> assertAmount(
                        "579.00",
                        quote.totalAmount()
                ),

                () -> assertAmount(
                        "79.00",
                        quote.shippingCharge()
                )
        );
    }

    @Test
    void rejectsEmptyCart() {

        assertThrows(
                ResponseStatusException.class,

                () -> service.calculate(
                        List.of(),
                        null
                )
        );
    }

    private void assertAmount(
            String expected,
            BigDecimal actual) {

        assertNotNull(actual);

        assertEquals(
                0,
                new BigDecimal(expected).compareTo(actual),

                "Expected amount: " + expected
                        + ", Actual amount: " + actual
        );
    }
}
