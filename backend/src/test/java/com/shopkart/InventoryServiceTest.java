package com.shopkart;

import com.shopkart.dto.StockRequest;
import com.shopkart.repository.CatalogRepository;
import com.shopkart.service.InventoryService;

import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class InventoryServiceTest {

    @Test
    void shouldRejectStockBelowReservedQuantity() {

        CatalogRepository repository =
            mock(CatalogRepository.class);

        when(repository.one(anyString(), eq(1L)))
            .thenReturn(Map.of(
                "id", 10L,
                "quantity", 20,
                "reserved_quantity", 15
            ));

        InventoryService service =
            new InventoryService(repository);

        StockRequest request =
            new StockRequest("OUT", 10, "Damaged items");

        ResponseStatusException exception =
            assertThrows(
                ResponseStatusException.class,
                () -> service.adjustStock(
                    1L, request, "admin@example.com"
                )
            );

        assertEquals(
            400,
            exception.getStatusCode().value()
        );

        verify(repository, never())
            .update(anyString(), any(), any());
    }
}