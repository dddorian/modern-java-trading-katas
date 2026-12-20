package com.modernjava.trading.events;

import com.modernjava.trading.domain.Order;

import java.util.Objects;

/** The order passed validation and entered the book. */
public final class OrderAccepted extends OrderEvent {

    private final Order order;

    public OrderAccepted(Order order) {
        super(order.getOrderId());
        this.order = order;
    }

    public Order getOrder() {
        return order;
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof OrderAccepted && order.equals(((OrderAccepted) o).order);
    }

    @Override
    public int hashCode() {
        return Objects.hash(order);
    }

    @Override
    public String toString() {
        return "OrderAccepted{" + order + "}";
    }
}
