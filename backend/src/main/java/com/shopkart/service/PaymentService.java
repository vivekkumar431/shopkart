package com.shopkart.service;

import com.shopkart.repository.CatalogRepository;
import com.shopkart.dto.payment.PaymentDtos.VerifyPaymentRequest;
import com.shopkart.util.PaymentSignatureUtils;

import org.springframework.stereotype.Service;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;

import java.util.*;

@Service
public class PaymentService {

    private final CatalogRepository repo;
    private final RazorpayService razorpay;
    private final PaymentTransactionService transactions;

    @Value("${app.razorpay.key-id}")
    private String keyId;

    @Value("${app.razorpay.key-secret}")
    private String keySecret;

    public PaymentService(
            CatalogRepository repo,
            RazorpayService razorpay,
            PaymentTransactionService transactions) {

        this.repo = repo;
        this.razorpay = razorpay;
        this.transactions = transactions;
    }

    public Map<String, Object> create(
            long userId,
            String checkoutId) {

        var payment = transactions.beginOnline(
                userId, checkoutId);

        var amount = PricingService.decimal(
                payment.get("amount"));

        String gatewayOrderId;

        if (Boolean.TRUE.equals(
                payment.get("newAttempt"))) {

            try {

                var order = razorpay.createOrder(
                        checkoutId, amount);

                if (order == null
                        || order.path("id").asText().isBlank()
                        || order.path("amount").asLong(-1) != RazorpayService.toPaise(amount)
                        || !"INR".equals(
                                order.path("currency").asText())) {

                    throw new IllegalStateException(
                            "Unexpected gateway response");
                }

                gatewayOrderId = order.path("id").asText();

                transactions.attachGatewayOrder(
                        checkoutId, gatewayOrderId);

            } catch (RuntimeException error) {

                transactions.markCreationUnknown(
                        checkoutId);

                throw new ResponseStatusException(
                        HttpStatus.SERVICE_UNAVAILABLE,
                        "Payment initialization needs reconciliation");
            }

        } else {

            if (payment.get("razorpay_order_id") == null

                    || !Set.of("PENDING", "FAILED")
                            .contains(payment.get("status"))) {

                throw ShoppingService.conflict(
                        "Payment is processing or requires review");
            }

            gatewayOrderId = payment.get("razorpay_order_id").toString();
        }

        return Map.of(
                "keyId", keyId,
                "checkoutId", checkoutId,
                "razorpayOrderId", gatewayOrderId,
                "amount", RazorpayService.toPaise(amount),
                "currency", "INR");
    }

    public Map<String, Object> verify(
            long userId,
            VerifyPaymentRequest request) {

        var payment = ownedPayment(
                userId, request.checkoutId());

        String storedOrderId = Objects.toString(
                payment.get("razorpay_order_id"), "");

        if (storedOrderId.isBlank()
                || !storedOrderId.equals(
                        request.razorpayOrderId())
                || !PaymentSignatureUtils.verifyPayment(
                        storedOrderId,
                        request.razorpayPaymentId(),
                        request.razorpaySignature(),
                        keySecret)) {

            throw ShoppingService.bad(
                    "Invalid payment signature");
        }

        var gatewayPayment = razorpay.fetchPayment(
                request.razorpayPaymentId());

        if (!storedOrderId.equals(
                gatewayPayment.path("order_id").asText())

                || !request.razorpayPaymentId().equals(
                        gatewayPayment.path("id").asText())) {

            throw ShoppingService.bad(
                    "Payment reference mismatch");
        }

        return transactions.acceptCaptured(
                gatewayPayment);
    }

    private Map<String, Object> ownedPayment(
            long userId,
            String checkoutId) {

        var rows = repo.list("""
                SELECT * FROM payments
                WHERE checkout_id = ?
                AND user_id = ?
                """, checkoutId, userId);

        if (rows.isEmpty()) {

            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Payment not found");
        }

        return rows.getFirst();
    }

    public Map<String, Object> status(
            long userId,
            String checkoutId) {

        var payment = ownedPayment(
                userId, checkoutId);

        String status = payment.get("status").toString();

        if (Set.of("CAPTURED", "COD_PENDING")
                .contains(status)) {

            return transactions.confirmation(checkoutId);
        }
        var recovery = repo.list("""
                SELECT r.status
                FROM refunds r
                WHERE r.gateway_payment_id = ?
                AND r.order_id IS NULL
                ORDER BY r.id DESC
                LIMIT 1
                """, payment.get("razorpay_payment_id"));
        if (!recovery.isEmpty()) {
            String refundStatus = recovery.getFirst().get("status").toString();
            return Map.of(
                    "status",
                    "PROCESSED".equals(refundStatus)
                            ? "PAYMENT_REFUNDED"
                            : "REFUND_PENDING");
        }

        return Map.of("status", status);
    }

    public Map<String, Object> checkoutDetails(
            long userId,
            String checkoutId) {

        var rows = repo.list("""
                SELECT id AS checkout_id,
                    total_amount, subtotal,
                    discount, gst_amount,
                    shipping_charge, status,
                    expires_at
                FROM checkout_sessions
                WHERE id = ? AND user_id = ?
                """, checkoutId, userId);

        if (rows.isEmpty()) {

            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Checkout not found");
        }

        return rows.getFirst();
    }
}