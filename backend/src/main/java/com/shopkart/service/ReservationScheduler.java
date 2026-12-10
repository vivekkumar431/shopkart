package com.shopkart.service;

import com.shopkart.repository.CatalogRepository;

import org.springframework.stereotype.Component;
import org.springframework.scheduling.annotation.Scheduled;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Component
public class ReservationScheduler {

    private static final Logger log =
        LoggerFactory.getLogger(
            ReservationScheduler.class
        );

    private final CatalogRepository repo;
    private final CheckoutService checkout;

    public ReservationScheduler(
        CatalogRepository repo,
        CheckoutService checkout
    ) {

        this.repo = repo;
        this.checkout = checkout;
    }

    @Scheduled(fixedDelay = 30000)
    public void releaseExpiredReservations() {

        var sessions = repo.list("""
            SELECT id, user_id
            FROM checkout_sessions
            WHERE status = 'RESERVED'
            AND expires_at <= CURRENT_TIMESTAMP
            ORDER BY expires_at
            LIMIT 100
            """);

        for (var session : sessions) {

            try {

                checkout.expire(
                    ShoppingService.number(
                        session, "user_id"
                    ),
                    session.get("id").toString()
                );

            } catch (Exception e) {

                log.error(
                    "Reservation release failed: {}",
                    session.get("id"),
                    e
                );
            }
        }
    }
}