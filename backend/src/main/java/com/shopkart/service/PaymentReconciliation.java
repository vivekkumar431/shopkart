
package com.shopkart.service;

import com.shopkart.repository.CatalogRepository;
import com.fasterxml.jackson.databind.ObjectMapper;

import org.springframework.stereotype.Component;
import org.springframework.scheduling.annotation.Scheduled;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Component
public class PaymentReconciliation {

    private static final Logger log =
            LoggerFactory.getLogger(
                    PaymentReconciliation.class
            );

    private final CatalogRepository repo;
    private final ObjectMapper mapper;
    private final RazorpayService razorpay;
    private final PaymentTransactionService transactions;

    public PaymentReconciliation(
            CatalogRepository repo,
            ObjectMapper mapper,
            RazorpayService razorpay,
            PaymentTransactionService transactions) {

        this.repo = repo;
        this.mapper = mapper;
        this.razorpay = razorpay;
        this.transactions = transactions;
    }

    // 1. Process Razorpay Webhooks

    @Scheduled(fixedDelay = 5000)
    public void processWebhooks() {

        var events = repo.list("""
                SELECT * FROM payment_events
                WHERE status = 'PENDING'
                AND attempts < 10
                ORDER BY id
                LIMIT 50
                """);

        for (var event : events) {

            long eventId = ShoppingService.number(
                    event, "id"
            );

            try {

                var payload = mapper.readTree(
                        event.get("payload").toString()
                );

                String type =
                        event.get("event_type").toString();

                var entity = payload.path("payload")
                        .path("payment")
                        .path("entity");

                if ("payment.captured".equals(type)) {

                    String paymentId =
                            entity.path("id").asText();

                    var verified =
                            razorpay.fetchPayment(paymentId);

                    transactions.acceptCaptured(verified);

                } else if ("payment.failed".equals(type)) {

                    repo.update("""
                            UPDATE payments
                            SET status = 'FAILED'
                            WHERE razorpay_order_id = ?
                            AND status = 'PENDING'
                            """,
                            entity.path("order_id").asText()
                    );
                }

                repo.update("""
                        UPDATE payment_events
                        SET status = 'PROCESSED',
                            processed_at = CURRENT_TIMESTAMP
                        WHERE id = ?
                        """, eventId);

            } catch (Exception error) {

                repo.update("""
                        UPDATE payment_events
                        SET attempts = attempts + 1
                        WHERE id = ?
                        """, eventId);

                repo.update("""
                        UPDATE payment_events
                        SET status = 'ERROR'
                        WHERE id = ?
                        AND attempts >= 10
                        """, eventId);

                log.error(
                        "Payment event processing failed: {}",
                        eventId,
                        error
                );
            }
        }
    }

    // 2. Reconcile Pending Payments

    @Scheduled(fixedDelay = 60000)
    public void reconcilePendingPayments() {

        var payments = repo.list("""
                SELECT razorpay_order_id
                FROM payments
                WHERE status IN ('PENDING', 'FAILED')
                AND razorpay_order_id IS NOT NULL
                AND updated_at >
                    DATE_SUB(CURRENT_TIMESTAMP, INTERVAL 7 DAY)
                ORDER BY updated_at
                LIMIT 100
                """);

        for (var payment : payments) {

            try {

                var response =
                        razorpay.fetchOrderPayments(
                                payment.get(
                                        "razorpay_order_id"
                                ).toString()
                        );

                for (var item : response.path("items")) {

                    if ("captured".equals(
                            item.path("status").asText())) {

                        transactions.acceptCaptured(item);
                    }
                }

            } catch (Exception error) {

                log.warn(
                        "Payment reconciliation failed for order {}",
                        payment.get("razorpay_order_id")
                );
            }
        }
    }

    // 3. Recover Uncertain Gateway Order Creation
    // Phase 8 - Step 30 (New Method)

    @Scheduled(fixedDelay = 60000)
    public void markStaleCreation() {

        repo.update("""
                UPDATE payments
                SET status = 'CREATION_UNKNOWN'
                WHERE status = 'CREATING'
                AND updated_at <
                    DATE_SUB(
                        CURRENT_TIMESTAMP,
                        INTERVAL 5 MINUTE
                    )
                """);
    }
}
