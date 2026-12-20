package com.modernjava.trading.events;

import java.util.Objects;

/** The order failed validation and never entered the book. */
public final class OrderRejected extends OrderEvent {

    private final String reason;

    public OrderRejected(String orderId, String reason) {
        super(orderId);
        this.reason = Objects.requireNonNull(reason, "reason");
    }

    public String getReason() {
        return reason;
    }

    @Override
    public boolean equals(Object o) {
        if (!(o instanceof OrderRejected)) {
            return false;
        }
        OrderRejected other = (OrderRejected) o;
        return getOrderId().equals(other.getOrderId()) && reason.equals(other.reason);
    }

    @Override
    public int hashCode() {
        return Objects.hash(getOrderId(), reason);
    }

    @Override
    public String toString() {
        return "OrderRejected{orderId=" + getOrderId() + ", reason=" + reason + "}";
    }
}
