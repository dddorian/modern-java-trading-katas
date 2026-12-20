package com.modernjava.trading.events;

import java.util.Objects;

/** A resting order was removed from the book before it fully traded. */
public record OrderCancelled(String orderId, long cancelledQuantity) implements OrderEvent {

    public OrderCancelled {
        Objects.requireNonNull(orderId, "orderId");
    }
}
