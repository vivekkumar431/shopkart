package com.shopkart.service;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.time.Duration;
import java.util.Locale;

@Service
public class RateLimitService {

    private record Window(
        long startedAt,
        int count
    ) {}

    private final Cache<String, Window> cache =
        Caffeine.newBuilder()
            .maximumSize(100_000)
            .expireAfterAccess(Duration.ofMinutes(30))
            .build();

    public void check(
        String action,
        String ip,
        String email,
        int limit,
        Duration duration
    ) {

        consume(
            action + ":ip:" + ip,
            limit * 5,
            duration
        );

        consume(
            action + ":account:" + ip + ":"
                + email.trim().toLowerCase(Locale.ROOT),
            limit,
            duration
        );
    }

    private void consume(
        String key,
        int limit,
        Duration duration
    ) {

        long now = System.currentTimeMillis();

        Window window = cache.asMap().compute(
            key,
            (ignored, previous) -> {

                if (previous == null
                    || now - previous.startedAt()
                        >= duration.toMillis()) {

                    return new Window(now, 1);
                }

                if (previous.count() >= limit) {

                    throw new ResponseStatusException(
                        HttpStatus.TOO_MANY_REQUESTS,
                        "Too many requests. Please try again later."
                    );
                }

                return new Window(
                    previous.startedAt(),
                    previous.count() + 1
                );
            }
        );
    }
}