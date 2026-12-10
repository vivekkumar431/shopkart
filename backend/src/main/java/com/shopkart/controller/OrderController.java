package com.shopkart.controller;

import com.shopkart.dto.order.OrderDtos.*;
import com.shopkart.service.*;
import jakarta.validation.Valid;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.*;
import java.io.IOException;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/orders")
public class OrderController {
    private final ShoppingService shopping;
    private final OrderQueryService queries;
    private final OrderService orders;
    private final ReturnService returns;
    private final InvoiceService invoices;

    public OrderController(
            ShoppingService shopping,
            OrderQueryService queries,
            OrderService orders,
            ReturnService returns,
            InvoiceService invoices) {
        this.shopping = shopping;
        this.queries = queries;
        this.orders = orders;
        this.returns = returns;
        this.invoices = invoices;
    }

    private long userId(Authentication auth) {
        return shopping.userId(auth.getName());
    }

    @GetMapping
    public Object list(
            Authentication auth,
            @RequestParam(required = false) String status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        return queries.list(
                userId(auth), status, null, page, size);
    }

    @GetMapping("/{id}")
    public Object details(
            Authentication auth,
            @PathVariable long id) {
        return queries.details(userId(auth), id);
    }

    @PostMapping("/{id}/cancel")
    public Object cancel(
            Authentication auth,
            @PathVariable long id,
            @Valid @RequestBody CancelRequest request) {
        orders.cancel(
                userId(auth),
                id,
                request.reason(),
                auth.getName());
        return Map.of("message", "Order cancelled");
    }

    @PostMapping("/{id}/returns")
    public Object requestReturn(
            Authentication auth,
            @PathVariable long id,
            @Valid @RequestBody ReturnRequest request) {
        long returnId = returns.request(
                userId(auth), id, request);
        return Map.of(
                "id", returnId,
                "message", "Return request submitted");
    }

    @GetMapping("/{id}/invoice")
    public ResponseEntity<byte[]> invoice(
            Authentication auth,
            @PathVariable long id) throws IOException {
        byte[] pdf = invoices.generate(
                userId(auth), id);
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(
                        HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=shopkart-"
                                + id + ".pdf")
                .cacheControl(CacheControl.noStore())
                .body(pdf);
    }
}