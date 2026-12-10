package com.shopkart;

import com.shopkart.repository.CatalogRepository;
import com.shopkart.service.StorefrontService;

import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class StorefrontServiceTest {

    @Test
    void shouldRejectInvalidPriceRange() {

        CatalogRepository repository =
            mock(CatalogRepository.class);

        StorefrontService service =
            new StorefrontService(repository);

        var exception = assertThrows(

            ResponseStatusException.class,

            () -> service.products(
                "",
                null,
                null,
                new BigDecimal("2000"),
                new BigDecimal("1000"),
                false,
                "latest",
                0,
                12
            )
        );

        assertEquals(
            400,
            exception.getStatusCode().value()
        );

        verifyNoInteractions(repository);
    }

    @Test
    void shouldRejectNegativePrice() {

        CatalogRepository repository =
            mock(CatalogRepository.class);

        StorefrontService service =
            new StorefrontService(repository);

        assertThrows(
            ResponseStatusException.class,
            () -> service.products(
                "",
                null,
                null,
                new BigDecimal("-100"),
                null,
                false,
                "latest",
                0,
                12
            )
        );
    }
}