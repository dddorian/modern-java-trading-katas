package com.modernjava.trading.events;

import com.modernjava.trading.domain.Order;

import java.util.Objects;

/** The order passed validation and entered the book. */
public record OrderAccepted(Order order) implements OrderEvent {

    public OrderAccepted {
        Objects.requireNonNull(order, "order");
    }

    @Override
    public String orderId() {
        return order.orderId();
    }
}
