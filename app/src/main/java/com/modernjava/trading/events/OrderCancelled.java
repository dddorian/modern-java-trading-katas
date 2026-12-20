package com.modernjava.trading.events;

import java.util.Objects;

/** A resting order was removed from the book before it fully traded. */
public final class OrderCancelled extends OrderEvent {

    private final long cancelledQuantity;

    public OrderCancelled(String orderId, long cancelledQuantity) {
        super(orderId);
        this.cancelledQuantity = cancelledQuantity;
    }

    public long getCancelledQuantity() {
        return cancelledQuantity;
    }

    @Override
    public boolean equals(Object o) {
        if (!(o instanceof OrderCancelled)) {
            return false;
        }
        OrderCancelled other = (OrderCancelled) o;
        return getOrderId().equals(other.getOrderId()) && cancelledQuantity == other.cancelledQuantity;
    }

    @Override
    public int hashCode() {
        return Objects.hash(getOrderId(), cancelledQuantity);
    }

    @Override
    public String toString() {
        return "OrderCancelled{orderId=" + getOrderId() + ", cancelledQuantity=" + cancelledQuantity + "}";
    }
}
