package com.modernjava.trading.events;

import java.util.Objects;

/** A resting order reached the end of the trading day without fully trading. */
public final class OrderExpired extends OrderEvent {

    private final long expiredQuantity;

    public OrderExpired(String orderId, long expiredQuantity) {
        super(orderId);
        this.expiredQuantity = expiredQuantity;
    }

    public long getExpiredQuantity() {
        return expiredQuantity;
    }

    @Override
    public boolean equals(Object o) {
        if (!(o instanceof OrderExpired)) {
            return false;
        }
        OrderExpired other = (OrderExpired) o;
        return getOrderId().equals(other.getOrderId()) && expiredQuantity == other.expiredQuantity;
    }

    @Override
    public int hashCode() {
        return Objects.hash(getOrderId(), expiredQuantity);
    }

    @Override
    public String toString() {
        return "OrderExpired{orderId=" + getOrderId() + ", expiredQuantity=" + expiredQuantity + "}";
    }
}
