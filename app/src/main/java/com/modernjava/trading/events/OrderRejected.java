package com.modernjava.trading.events;

import java.util.Objects;

/** The order failed validation and never entered the book. */
public record OrderRejected(String orderId, String reason) implements OrderEvent {

    public OrderRejected {
        Objects.requireNonNull(orderId, "orderId");
        Objects.requireNonNull(reason, "reason");
    }
}
