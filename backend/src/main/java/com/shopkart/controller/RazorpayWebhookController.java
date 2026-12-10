package com.shopkart.controller;

import com.shopkart.repository.CatalogRepository;
import com.shopkart.util.PaymentSignatureUtils;

import com.fasterxml.jackson.databind.ObjectMapper;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/webhooks")
public class RazorpayWebhookController {

    private final CatalogRepository repo;
    private final ObjectMapper mapper;

    @Value("${app.razorpay.webhook-secret}")
    private String webhookSecret;

    public RazorpayWebhookController(
        CatalogRepository repo,
        ObjectMapper mapper
    ) {

        this.repo = repo;
        this.mapper = mapper;
    }

    @PostMapping("/razorpay")
    public ResponseEntity<Void> webhook(

        @RequestHeader(
            value = "X-Razorpay-Signature",
            required = false
        )
        String signature,

        @RequestHeader(
            value = "x-razorpay-event-id",
            required = false
        )
        String eventId,

        @RequestBody byte[] rawBody

    ) throws Exception {

        if (
            eventId == null
            || eventId.isBlank()
            || eventId.length() > 150
            || rawBody.length > 262144

            || !PaymentSignatureUtils.verify(
                rawBody,
                signature,
                webhookSecret
            )
        ) {

            return ResponseEntity.badRequest().build();
        }

        var payload = mapper.readTree(rawBody);

        String eventType =
            payload.path("event").asText();

        if (eventType.isBlank() ||
            eventType.length() > 100) {

            return ResponseEntity.badRequest().build();
        }

        repo.update("""
            INSERT INTO payment_events(
                event_id, event_type, payload
            )
            VALUES (?, ?, ?)
            ON DUPLICATE KEY UPDATE
                event_id = event_id
            """,
            eventId,
            eventType,
            mapper.writeValueAsString(payload)
        );

        return ResponseEntity.ok().build();
    }
}