
package com.shopkart.service;

import com.fasterxml.jackson.databind.JsonNode;

import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class PaymentReconciliationService {

    private static final Logger log =
            LoggerFactory.getLogger(
                    PaymentReconciliationService.class
            );

    private final JdbcTemplate jdbc;
    private final RazorpayService razorpayService;

    // =====================================================
    // 1. CONSTRUCTOR
    // =====================================================

    public PaymentReconciliationService(
            JdbcTemplate jdbc,
            RazorpayService razorpayService
    ) {
        this.jdbc = jdbc;
        this.razorpayService = razorpayService;
    }

    // =====================================================
    // 2. RECONCILE PAYMENT
    // =====================================================

    public Map<String, Object> reconcile(long paymentId) {

        if (paymentId <= 0) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid payment ID"
            );
        }

        // -------------------------------------------------
        // 2.1 FETCH LOCAL PAYMENT DETAILS
        // -------------------------------------------------

        List<Map<String, Object>> rows =
                jdbc.queryForList("""
                        SELECT
                            id,
                            amount,
                            currency,
                            status,
                            payment_method,
                            razorpay_payment_id,
                            razorpay_order_id
                        FROM payments
                        WHERE id = ?
                        """,
                        paymentId
                );

        // -------------------------------------------------
        // 2.2 VALIDATE PAYMENT EXISTS
        // -------------------------------------------------

        if (rows.isEmpty()) {

            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Payment not found"
            );
        }

        Map<String, Object> local = rows.getFirst();

        // -------------------------------------------------
        // 2.3 VALIDATE PAYMENT METHOD
        // -------------------------------------------------

        String paymentMethod =
                stringValue(local.get("payment_method"));

        if (!"RAZORPAY".equals(paymentMethod)) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Only Razorpay payments can be reconciled"
            );
        }

        // -------------------------------------------------
        // 2.4 VALIDATE GATEWAY PAYMENT ID
        // -------------------------------------------------

        String gatewayId = stringValue(
                local.get("razorpay_payment_id")
        );

        if (gatewayId == null || gatewayId.isBlank()) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Gateway payment ID unavailable"
            );
        }

        // -------------------------------------------------
        // 2.5 LOCAL PAYMENT INFORMATION
        // -------------------------------------------------

        BigDecimal localAmount = new BigDecimal(
                local.get("amount").toString()
        );

        String localStatus =
                stringValue(local.get("status"));

        String localCurrency =
                stringValue(local.get("currency"));

        String localOrderId =
                stringValue(local.get("razorpay_order_id"));

        // -------------------------------------------------
        // 2.6 GATEWAY PAYMENT INFORMATION
        // -------------------------------------------------

        BigDecimal gatewayAmount = null;

        String gatewayStatus = null;

        String result;

        String remarks;

        // -------------------------------------------------
        // 2.7 FETCH PAYMENT FROM RAZORPAY
        // -------------------------------------------------

        try {

            // CORRECTED: JsonNode instead of Map

            JsonNode payment =
                    razorpayService.fetchPayment(gatewayId);

            // Validate Razorpay response

            if (payment == null || !payment.isObject()) {

                throw new IllegalStateException(
                        "Invalid gateway payment response"
                );
            }

            // ---------------------------------------------
            // FETCH AND VALIDATE GATEWAY AMOUNT
            // ---------------------------------------------

            JsonNode amount = payment.get("amount");

            if (amount == null
                    || amount.isNull()
                    || !amount.isIntegralNumber()
                    || amount.bigIntegerValue().signum() < 0) {

                throw new IllegalStateException(
                        "Invalid gateway payment amount"
                );
            }

            // Razorpay returns amount in paise.
            // Convert paise into rupees.

            gatewayAmount = amount.decimalValue()
                    .movePointLeft(2);

            // ---------------------------------------------
            // FETCH GATEWAY PAYMENT STATUS
            // ---------------------------------------------

            gatewayStatus = payment.path("status")
                    .asText(null);

            // Fetch gateway currency

            String gatewayCurrency =
                    payment.path("currency")
                            .asText(null);

            // Fetch gateway payment ID

            String returnedId =
                    payment.path("id")
                            .asText(null);

            // Fetch gateway order ID

            String gatewayOrderId =
                    payment.path("order_id")
                            .asText(null);

            // ---------------------------------------------
            // 2.8 COMPARE PAYMENT STATUS
            // ---------------------------------------------

            boolean statusMatches =
                    localStatus != null && switch (localStatus) {

                        case "PAID", "CAPTURED", "SUCCESS" ->
                                "captured".equals(gatewayStatus);

                        case "FAILED" ->
                                "failed".equals(gatewayStatus);

                        case "REFUNDED" ->
                                "refunded".equals(gatewayStatus);

                        default -> false;
                    };

            // ---------------------------------------------
            // 2.9 COMPARE PAYMENT DETAILS
            // ---------------------------------------------

            boolean idMatches =
                    gatewayId.equals(returnedId);

            boolean amountMatches =
                    localAmount.compareTo(gatewayAmount) == 0;

            boolean currencyMatches =
                    "INR".equals(localCurrency)
                            && localCurrency.equals(
                                    gatewayCurrency
                            );

            boolean orderMatches =
                    localOrderId != null
                            && localOrderId.equals(
                                    gatewayOrderId
                            );

            // All payment details must match

            boolean matched =
                    idMatches
                            && amountMatches
                            && currencyMatches
                            && orderMatches
                            && statusMatches;

            // ---------------------------------------------
            // 2.10 DETERMINE RECONCILIATION RESULT
            // ---------------------------------------------

            result = matched
                    ? "MATCHED"
                    : "MISMATCH";

            remarks = matched
                    ? "Payment records match"
                    : "Manual review required"
                        + " | ID match: " + idMatches
                        + " | Amount match: " + amountMatches
                        + " | Currency match: " + currencyMatches
                        + " | Order match: " + orderMatches
                        + " | Status match: " + statusMatches;

        } catch (Exception exception) {

            result = "ERROR";

            remarks = "Unable to verify gateway payment";

            log.warn(
                    "Payment reconciliation failed for "
                            + "payment ID {}. Exception type: {}",
                    paymentId,
                    exception.getClass().getSimpleName()
            );
        }

        // -------------------------------------------------
        // 2.11 SAVE RECONCILIATION HISTORY
        // -------------------------------------------------

        jdbc.update("""
                INSERT INTO payment_reconciliation (
                    local_payment_id,
                    gateway_payment_id,
                    local_amount,
                    gateway_amount,
                    local_status,
                    gateway_status,
                    result,
                    remarks
                )
                VALUES (?, ?, ?, ?, ?, ?, ?, ?)
                """,
                paymentId,
                gatewayId,
                localAmount,
                gatewayAmount,
                localStatus,
                gatewayStatus,
                result,
                remarks
        );

        // -------------------------------------------------
        // 2.12 PREPARE RESPONSE
        // -------------------------------------------------

        Map<String, Object> response =
                new LinkedHashMap<>();

        response.put(
                "paymentId",
                paymentId
        );

        response.put(
                "gatewayPaymentId",
                gatewayId
        );

        response.put(
                "localAmount",
                localAmount
        );

        response.put(
                "gatewayAmount",
                gatewayAmount
        );

        response.put(
                "localStatus",
                localStatus
        );

        response.put(
                "gatewayStatus",
                gatewayStatus
        );

        response.put(
                "result",
                result
        );

        response.put(
                "remarks",
                remarks
        );

        return response;
    }

    // =====================================================
    // 3. GET RECONCILIATION HISTORY
    // =====================================================

    public List<Map<String, Object>> history() {

        return jdbc.queryForList("""
                SELECT
                    id,
                    local_payment_id,
                    gateway_payment_id,
                    local_amount,
                    gateway_amount,
                    local_status,
                    gateway_status,
                    result,
                    remarks,
                    checked_at
                FROM payment_reconciliation
                ORDER BY id DESC
                LIMIT 200
                """);
    }

    // =====================================================
    // 4. NULL-SAFE STRING CONVERSION
    // =====================================================

    private String stringValue(Object value) {

        return value == null
                ? null
                : value.toString();
    }
}
