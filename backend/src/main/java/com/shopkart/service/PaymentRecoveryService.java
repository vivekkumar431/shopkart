
package com.shopkart.service;

import com.shopkart.repository.CatalogRepository;

import org.springframework.stereotype.Component;
import org.springframework.scheduling.annotation.Scheduled;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.math.BigDecimal;

@Component
public class PaymentRecoveryService {

    private static final Logger log =
            LoggerFactory.getLogger(PaymentRecoveryService.class);

    private final CatalogRepository repo;
    private final RazorpayService razorpay;

    public PaymentRecoveryService(
            CatalogRepository repo,
            RazorpayService razorpay) {

        this.repo = repo;
        this.razorpay = razorpay;
    }

    @Scheduled(fixedDelay = 60000)
    public void recoverLatePayments() {

        var exceptions = repo.list("""
                SELECT * FROM payment_exceptions
                WHERE status = 'REVIEW_REQUIRED'
                AND reason IN (
                    'Payment captured after reservation expiry',
                    'Additional captured payment'
                )
                ORDER BY id
                LIMIT 50
                """);

        for (var row : exceptions) {

            String paymentId =
                    row.get("razorpay_payment_id").toString();

            try {

                var payment = razorpay.fetchPayment(paymentId);

                // Validate payment status
                if (!"captured".equals(
                        payment.path("status").asText())) {
                    continue;
                }

                // Validate currency
                if (!"INR".equals(
                        payment.path("currency").asText())) {
                    continue;
                }

                // Validate payment ID
                if (!paymentId.equals(
                        payment.path("id").asText())) {
                    continue;
                }

                // Validate Razorpay order ID
                if (!row.get("razorpay_order_id")
                        .toString()
                        .equals(payment.path("order_id").asText())) {
                    continue;
                }

                // Check whether a valid order already exists
                long validOrder = repo.count("""
                        SELECT COUNT(*)
                        FROM payments p
                        JOIN orders o ON o.payment_id = p.id
                        WHERE p.razorpay_payment_id = ?
                        """, paymentId);

                if (validOrder > 0) {
                    continue;
                }

                // Get captured and refunded amounts
                long captured =
                        payment.path("amount").asLong(-1);

                long refunded =
                        payment.path("amount_refunded").asLong(-1);

                if (captured <= 0 || refunded != 0) {

                    log.warn(
                            "Payment requires manual review: {}",
                            paymentId);

                    continue;
                }

                // Convert paise to rupees
                BigDecimal refundAmount =
                        BigDecimal.valueOf(captured, 2);

                // Create refund request
                repo.update("""
                        INSERT INTO refunds(
                            source_key,
                            gateway_payment_id,
                            amount,
                            refund_method,
                            reason,
                            status
                        )
                        VALUES (
                            ?, ?, ?, 'RAZORPAY', ?, 'QUEUED'
                        )
                        ON DUPLICATE KEY UPDATE
                            source_key = source_key
                        """,
                        "RECOVERY-" + paymentId,
                        paymentId,
                        refundAmount,
                        row.get("reason"));

                // Update payment exception status
                repo.update("""
                        UPDATE payment_exceptions
                        SET status = 'REFUND_QUEUED'
                        WHERE razorpay_payment_id = ?
                        AND status = 'REVIEW_REQUIRED'
                        """, paymentId);

                log.info(
                        "Refund queued for payment: {}",
                        paymentId);

            } catch (Exception error) {

                log.error(
                        "Payment recovery failed for payment: {}",
                        paymentId,
                        error);
            }
        }
    }
}
