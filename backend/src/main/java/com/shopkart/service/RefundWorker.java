
package com.shopkart.service;

import com.shopkart.repository.CatalogRepository;
import org.springframework.stereotype.Component;
import org.springframework.scheduling.annotation.Scheduled;

import java.util.Map;

@Component
public class RefundWorker {

    private final CatalogRepository repo;
    private final RazorpayService razorpay;
    private final RefundService refunds;

    public RefundWorker(
            CatalogRepository repo,
            RazorpayService razorpay,
            RefundService refunds) {

        this.repo = repo;
        this.razorpay = razorpay;
        this.refunds = refunds;
    }

    @Scheduled(fixedDelay = 10000)
    public void submitRefunds() {

        var rows = repo.list("""
                SELECT * FROM refunds
                WHERE status = 'QUEUED'
                AND refund_method = 'RAZORPAY'
                ORDER BY id
                LIMIT 20
                """);

        for (var row : rows) {

            long id = ShoppingService.number(row, "id");

            int claimed = repo.update("""
                    UPDATE refunds
                    SET status = 'SUBMITTING'
                    WHERE id = ?
                    AND status = 'QUEUED'
                    """, id);

            if (claimed != 1) {
                continue;
            }

            try {

                var result = razorpay.createRefund(
                        row.get("gateway_payment_id").toString(),
                        PricingService.decimal(row.get("amount")),
                        "SKR-" + id
                );

                refunds.applyGatewayResult(id, result);

            } catch (Exception error) {

                repo.update("""
                        UPDATE refunds
                        SET status = 'UNKNOWN',
                            failure_reason =
                            'Gateway result requires reconciliation'
                        WHERE id = ?
                        AND status = 'SUBMITTING'
                        """, id);
            }
        }
    }

    @Scheduled(fixedDelay = 60000)
    public void reconcileRefunds() {

        repo.update("""
                UPDATE refunds
                SET status = 'UNKNOWN'
                WHERE status = 'SUBMITTING'
                AND updated_at < DATE_SUB(
                    CURRENT_TIMESTAMP,
                    INTERVAL 5 MINUTE
                )
                """);

        var rows = repo.list("""
                SELECT * FROM refunds
                WHERE status IN ('PENDING', 'UNKNOWN')
                ORDER BY updated_at
                LIMIT 100
                """);

        for (var row : rows) {

            long id = ShoppingService.number(row, "id");

            try {

                if (row.get("gateway_refund_id") != null) {

                    var result = razorpay.fetchRefund(
                            row.get("gateway_refund_id").toString()
                    );

                    refunds.applyGatewayResult(id, result);

                } else {

                    recoverUnknown(row, id);
                }

            } catch (Exception error) {

                repo.update("""
                        UPDATE refunds
                        SET failure_reason =
                            'Reconciliation temporarily unavailable',
                            updated_at = CURRENT_TIMESTAMP
                        WHERE id = ?
                        AND status IN ('PENDING', 'UNKNOWN')
                        """, id);
            }
        }
    }

    private void recoverUnknown(
            Map<String, Object> row,
            long id) {

        String paymentId =
                row.get("gateway_payment_id").toString();

        for (int skip = 0; skip < 10000; skip += 100) {

            var response = razorpay.fetchPaymentRefunds(
                    paymentId,
                    skip
            );

            var items = response.path("items");

            for (var item : items) {

                if (("SKR-" + id).equals(
                        item.path("receipt").asText())) {

                    refunds.applyGatewayResult(id, item);
                    return;
                }
            }

            if (items.size() < 100) {
                break;
            }
        }

        // Do not blindly resubmit an uncertain refund.
        repo.update("""
                UPDATE refunds
                SET updated_at = CURRENT_TIMESTAMP
                WHERE id = ?
                AND status = 'UNKNOWN'
                """, id);
    }
}
