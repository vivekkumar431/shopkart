package com.shopkart.service;

import com.fasterxml.jackson.databind.JsonNode;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.math.BigDecimal;
import java.util.Map;

@Service
public class RazorpayService {

    private final RestClient client;

    public RazorpayService(

            @Qualifier("razorpayClient") RestClient client

    ) {
        this.client = client;
    }

    public static long toPaise(BigDecimal amount) {

        return amount.movePointRight(2)
                .longValueExact();
    }

    public JsonNode createOrder(
            String checkoutId,
            BigDecimal amount) {

        return client.post()
                .uri("/orders")
                .body(Map.of(
                        "amount", toPaise(amount),
                        "currency", "INR",
                        "receipt", checkoutId,
                        "notes", Map.of(
                                "checkout_id", checkoutId)))
                .retrieve()
                .body(JsonNode.class);
    }

    public JsonNode fetchPayment(String paymentId) {

        return client.get()
                .uri("/payments/{id}", paymentId)
                .retrieve()
                .body(JsonNode.class);
    }

    public JsonNode fetchOrder(String orderId) {

        return client.get()
                .uri("/orders/{id}", orderId)
                .retrieve()
                .body(JsonNode.class);
    }

    public JsonNode fetchOrderPayments(String orderId) {

        return client.get()
                .uri("/orders/{id}/payments", orderId)
                .retrieve()
                .body(JsonNode.class);
    }

    public JsonNode createRefund(
            String paymentId,
            BigDecimal amount,
            String receipt) {
        return client.post()
                .uri("/payments/{id}/refund", paymentId)
                .body(Map.of(
                        "amount", toPaise(amount),
                        "speed", "normal",
                        "receipt", receipt))
                .retrieve()
                .body(JsonNode.class);
    }

    public JsonNode fetchRefund(String refundId) {
        return client.get()
                .uri("/refunds/{id}", refundId).retrieve()
                .body(JsonNode.class);
    }

    public JsonNode fetchPaymentRefunds(
            String paymentId,
            int skip) {
        return client.get()
                .uri(builder -> builder
                        .path("/payments/{id}/refunds")
                        .queryParam("count", 100)
                        .queryParam("skip", skip)
                        .build(paymentId))
                .retrieve()
                .body(JsonNode.class);
    }

}