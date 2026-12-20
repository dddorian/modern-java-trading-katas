package com.modernjava.trading.domain;

import java.util.Objects;

/** An immutable limit order. Prices are in integer ticks to avoid floating point. */
public record Order(String orderId, String symbol, Side side, long priceTicks, long quantity) {

    public Order {
        Objects.requireNonNull(orderId, "orderId");
        Objects.requireNonNull(symbol, "symbol");
        Objects.requireNonNull(side, "side");
        if (orderId.isBlank()) {
            throw new IllegalArgumentException("orderId must not be blank");
        }
    }
}
