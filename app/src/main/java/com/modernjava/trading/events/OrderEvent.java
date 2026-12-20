package com.modernjava.trading.events;

import java.util.Objects;

/**
 * Base class for everything the order book reports. Java 11 has no sealed types,
 * so nothing stops a new subclass from appearing that consumers don't handle.
 */
public abstract class OrderEvent {

    private final String orderId;

    protected OrderEvent(String orderId) {
        this.orderId = Objects.requireNonNull(orderId, "orderId");
    }

    public String getOrderId() {
        return orderId;
    }
}
