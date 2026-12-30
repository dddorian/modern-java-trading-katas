package com.modernjava.trading.domain;

import java.util.Objects;

/**
 * An immutable limit order represented as a Java record.
 *
 * <p>Prices are stored as integer ticks to avoid floating-point arithmetic.
 * The record validates that its identifier, symbol and side are not {@code null};
 * it does not constrain {@code priceTicks} or {@code quantity}.
 *
 * @param orderId    the unique identifier of the order
 * @param symbol     the instrument or symbol being traded
 * @param side       whether the order is buying or selling
 * @param priceTicks the limit price expressed in integer ticks
 * @param quantity   the number of units requested
 */
public record Order(String orderId, String symbol, Side side, long priceTicks, long quantity) {

    public Order {
        Objects.requireNonNull(orderId, "orderId");
        Objects.requireNonNull(symbol, "symbol");
        Objects.requireNonNull(side, "side");
        if (orderId.isBlank()) {
            throw new IllegalArgumentException("orderId cannot be blank");
        }
    }
}
