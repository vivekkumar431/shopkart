package com.shopkart.util;

import com.shopkart.enums.OrderStatus;
import java.util.Map;
import java.util.Set;

public final class OrderTransitions {
    private OrderTransitions() {
    }

    private static final Map<OrderStatus, Set<OrderStatus>> ALLOWED = Map.of(
            OrderStatus.CONFIRMED,
            Set.of(OrderStatus.PROCESSING,
                    OrderStatus.CANCELLED),
            OrderStatus.PROCESSING,
            Set.of(OrderStatus.PACKED,
                    OrderStatus.CANCELLED),
            OrderStatus.PACKED,
            Set.of(OrderStatus.SHIPPED,
                    OrderStatus.CANCELLED),
            OrderStatus.SHIPPED,
            Set.of(OrderStatus.OUT_FOR_DELIVERY),
            OrderStatus.OUT_FOR_DELIVERY,
            Set.of(OrderStatus.DELIVERED),
            OrderStatus.DELIVERED,
            Set.of(),
            OrderStatus.CANCELLED,
            Set.of());

    public static boolean allowed(
            OrderStatus current,
            OrderStatus next) {
        return ALLOWED
                .getOrDefault(current, Set.of())
                .contains(next);
    }

    public static boolean cancellable(
            OrderStatus status) {
        return allowed(
                status, OrderStatus.CANCELLED);
    }
}