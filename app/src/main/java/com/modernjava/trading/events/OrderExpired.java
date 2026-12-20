package com.modernjava.trading.events;

import java.util.Objects;

/** A resting order reached the end of the trading day without fully trading. */
public record OrderExpired(String orderId, long expiredQuantity) implements OrderEvent {

    public OrderExpired {
        Objects.requireNonNull(orderId, "orderId");
    }
}
