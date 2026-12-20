package com.modernjava.trading.domain;

import java.util.Objects;

/**
 * An immutable limit order. Prices are in integer ticks to avoid floating point.
 *
 * <p>Written in the Java 11 style: a final class with a constructor, getters,
 * equals, hashCode and toString, all by hand.
 */
public final class Order {

    private final String orderId;
    private final String symbol;
    private final Side side;
    private final long priceTicks;
    private final long quantity;

    public Order(String orderId, String symbol, Side side, long priceTicks, long quantity) {
        this.orderId = Objects.requireNonNull(orderId, "orderId");
        this.symbol = Objects.requireNonNull(symbol, "symbol");
        this.side = Objects.requireNonNull(side, "side");
        this.priceTicks = priceTicks;
        this.quantity = quantity;
    }

    public String getOrderId() {
        return orderId;
    }

    public String getSymbol() {
        return symbol;
    }

    public Side getSide() {
        return side;
    }

    public long getPriceTicks() {
        return priceTicks;
    }

    public long getQuantity() {
        return quantity;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (o == null || getClass() != o.getClass()) {
            return false;
        }
        Order other = (Order) o;
        return priceTicks == other.priceTicks
                && quantity == other.quantity
                && orderId.equals(other.orderId)
                && symbol.equals(other.symbol)
                && side == other.side;
    }

    @Override
    public int hashCode() {
        return Objects.hash(orderId, symbol, side, priceTicks, quantity);
    }

    @Override
    public String toString() {
        return "Order{orderId=" + orderId + ", symbol=" + symbol + ", side=" + side
                + ", priceTicks=" + priceTicks + ", quantity=" + quantity + "}";
    }
}
