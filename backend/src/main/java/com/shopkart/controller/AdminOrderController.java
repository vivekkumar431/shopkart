package com.shopkart.controller;

import com.shopkart.dto.order.OrderDtos.*;
import com.shopkart.repository.CatalogRepository;
import com.shopkart.service.*;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/admin")
@PreAuthorize("hasRole('ADMIN')")
public class AdminOrderController {
    private final OrderQueryService queries;
    private final OrderService orders;
    private final ShipmentService shipments;
    private final ReturnService returns;
    private final RefundService refunds;
    private final CatalogRepository repo;

    public AdminOrderController(
            OrderQueryService queries,
            OrderService orders,
            ShipmentService shipments,
            ReturnService returns,
            RefundService refunds,
            CatalogRepository repo) {
        this.queries = queries;
        this.orders = orders;
        this.shipments = shipments;
        this.returns = returns;
        this.refunds = refunds;
        this.repo = repo;
    }

    @GetMapping("/orders")
    public Object list(
            @RequestParam(required = false) String status,
            @RequestParam(defaultValue = "") String search,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return queries.list(
                null, status, search, page, size);
    }

    @GetMapping("/orders/{id}")
    public Object details(@PathVariable long id) {
        return queries.details(null, id);
    }

    @PatchMapping("/orders/{id}/status")
    public Object status(
            @PathVariable long id,
            @Valid @RequestBody StatusRequest request,
            Authentication auth) {
        orders.updateStatus(
                id,
                request.status(),
                request.remarks(),
                auth.getName());
        return Map.of("message", "Status updated");
    }

    @PostMapping("/orders/{id}/cancel")
    public Object cancel(
            @PathVariable long id,
            @Valid @RequestBody CancelRequest request,
            Authentication auth) {
        orders.cancel(
                null, id,
                request.reason(), auth.getName());
        return Map.of("message", "Order cancelled");
    }

    @PostMapping("/orders/{id}/shipment")
    public Object ship(
            @PathVariable long id,
            @Valid @RequestBody ShipmentRequest request,
            Authentication auth) {
        shipments.ship(id, request, auth.getName());
        return Map.of("message", "Shipment created");
    }

    @GetMapping("/returns")
    public Object listReturns() {
        return repo.list("""
                SELECT * FROM returns
                ORDER BY id DESC LIMIT 100
                """);
    }

    @PatchMapping("/returns/{id}")
    public Object decideReturn(
            @PathVariable long id,
            @Valid @RequestBody ReturnDecision request) {
        returns.decide(id, request);
        return Map.of("message", "Return updated");
    }

    @PostMapping("/returns/{id}/receive")
    public Object receive(@PathVariable long id,
            @RequestParam(defaultValue = "false") boolean restock,
            Authentication auth) {
        returns.receive(id, restock, auth.getName());
        return Map.of("message", "Return received");
    }

    @GetMapping("/refunds")
    public Object listRefunds() {
        return repo.list("""
                SELECT * FROM refunds
                ORDER BY id DESC LIMIT 100
                """);
    }

    @PostMapping("/refunds/{id}/manual-confirm")
    public Object confirmManual(
            @PathVariable long id,
            @Valid @RequestBody ManualRefundRequest request) {
        refunds.confirmManual(
                id, request.payoutReference());
        return Map.of("message", "Refund recorded");
    }
}
