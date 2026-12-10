
package com.shopkart;

import com.shopkart.enums.OrderStatus;
import com.shopkart.util.OrderTransitions;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class OrderTransitionsTest {

    @Test
    void confirmedCanBecomeProcessing() {

        assertTrue(OrderTransitions.allowed(
                OrderStatus.CONFIRMED,
                OrderStatus.PROCESSING
        ));
    }

    @Test
    void packedCanBecomeShipped() {

        assertTrue(OrderTransitions.allowed(
                OrderStatus.PACKED,
                OrderStatus.SHIPPED
        ));
    }

    @Test
    void confirmedCannotBecomeDeliveredDirectly() {

        assertFalse(OrderTransitions.allowed(
                OrderStatus.CONFIRMED,
                OrderStatus.DELIVERED
        ));
    }

    @Test
    void shippedCannotBeCancelled() {

        assertFalse(OrderTransitions.cancellable(
                OrderStatus.SHIPPED
        ));
    }

    @Test
    void packedCanBeCancelled() {

        assertTrue(OrderTransitions.cancellable(
                OrderStatus.PACKED
        ));
    }

    @Test
    void cancelledCannotBeShipped() {

        assertFalse(OrderTransitions.allowed(
                OrderStatus.CANCELLED,
                OrderStatus.SHIPPED
        ));
    }

    @Test
    void deliveredCannotReturnToProcessing() {

        assertFalse(OrderTransitions.allowed(
                OrderStatus.DELIVERED,
                OrderStatus.PROCESSING
        ));
    }
}
