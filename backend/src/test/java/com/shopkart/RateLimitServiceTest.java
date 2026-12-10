package com.shopkart;

import com.shopkart.service.RateLimitService;

import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;

import java.time.Duration;

import static org.junit.jupiter.api.Assertions.*;

class RateLimitServiceTest {

    @Test
    void shouldBlockExcessiveLoginRequests() {

        RateLimitService service =
            new RateLimitService();

        for (int i = 0; i < 5; i++) {

            assertDoesNotThrow(() ->
                service.check(
                    "login",
                    "127.0.0.1",
                    "customer@example.com",
                    5,
                    Duration.ofMinutes(1)
                )
            );
        }

        ResponseStatusException exception =
            assertThrows(
                ResponseStatusException.class,
                () -> service.check(
                    "login",
                    "127.0.0.1",
                    "customer@example.com",
                    5,
                    Duration.ofMinutes(1)
                )
            );

        assertEquals(
            429,
            exception.getStatusCode().value()
        );
    }
}