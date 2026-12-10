
package com.shopkart.service;

import com.shopkart.repository.CatalogRepository;
import com.shopkart.dto.order.OrderDtos.ShipmentRequest;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.net.URI;

@Service
public class ShipmentService {

    private final CatalogRepository repo;
    private final OrderService orders;
    private final OrderNotificationService notifications;
    private final NotificationService notificationService;

    // =====================================================
    // 1. CONSTRUCTOR
    // =====================================================

    public ShipmentService(
            CatalogRepository repo,
            OrderService orders,
            OrderNotificationService notifications,
            NotificationService notificationService
    ) {
        this.repo = repo;
        this.orders = orders;
        this.notifications = notifications;
        this.notificationService = notificationService;
    }

    // =====================================================
    // 2. CREATE SHIPMENT
    // =====================================================

    @Transactional
    public void ship(
            long orderId,
            ShipmentRequest request,
            String actor
    ) {

        // -------------------------------------------------
        // 2.1 Get and lock order
        // -------------------------------------------------

        var order = repo.one("""
                SELECT *
                FROM orders
                WHERE id = ?
                FOR UPDATE
                """,
                orderId
        );

        // -------------------------------------------------
        // 2.2 Validate order status
        // -------------------------------------------------

        if (!"PACKED".equals(order.get("order_status"))) {

            throw ShoppingService.conflict(
                    "Only packed orders can be shipped"
            );
        }

        // -------------------------------------------------
        // 2.3 Validate tracking URL
        // -------------------------------------------------

        String url = request.trackingUrl();

        if (url != null && !url.isBlank()) {

            try {

                URI uri = URI.create(url);

                if (!"https".equalsIgnoreCase(uri.getScheme())
                        || uri.getHost() == null
                        || uri.getUserInfo() != null) {

                    throw new IllegalArgumentException();
                }

            } catch (IllegalArgumentException error) {

                throw ShoppingService.bad(
                        "Invalid HTTPS tracking URL"
                );
            }
        }

        // -------------------------------------------------
        // 2.4 Create shipment record
        // -------------------------------------------------

        repo.update("""
                INSERT INTO shipments (
                    order_id,
                    courier_name,
                    tracking_number,
                    tracking_url,
                    status
                )
                VALUES (?, ?, ?, ?, 'SHIPPED')
                """,
                orderId,
                request.courierName(),
                request.trackingNumber(),
                url
        );

        // -------------------------------------------------
        // 2.5 Update order status
        // -------------------------------------------------

        repo.update("""
                UPDATE orders
                SET order_status = 'SHIPPED'
                WHERE id = ?
                """,
                orderId
        );

        // -------------------------------------------------
        // 2.6 Create order status history
        // -------------------------------------------------

        orders.history(
                orderId,
                "PACKED",
                "SHIPPED",
                "Courier: " + request.courierName(),
                actor
        );

        // -------------------------------------------------
        // 2.7 Existing email notification
        // -------------------------------------------------

        notifications.queue(
                orderId,
                "SHIPPED-" + orderId,
                "Your ShopKart order has shipped",
                "Courier: " + request.courierName()
                        + "\nTracking number: "
                        + request.trackingNumber()
        );

        // -------------------------------------------------
        // 2.8 Get customer user ID
        // -------------------------------------------------

        long userId = ShoppingService.number(
                order,
                "user_id"
        );

        // -------------------------------------------------
        // 2.9 PHASE 10: NEW IN-APP NOTIFICATION
        // -------------------------------------------------

        notificationService.notifyUser(
                userId,
                "Order shipped",
                "Your order #" + orderId
                        + " has been shipped.",
                "SHIPPING",
                false
        );
    }
}
