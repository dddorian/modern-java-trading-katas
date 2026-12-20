package com.modernjava.trading.book;

import java.util.Objects;

/** Aggregated view of one price in the book: total quantity and number of orders. */
public final class PriceLevel {

    private final long priceTicks;
    private final long totalQuantity;
    private final int orderCount;

    public PriceLevel(long priceTicks, long totalQuantity, int orderCount) {
        this.priceTicks = priceTicks;
        this.totalQuantity = totalQuantity;
        this.orderCount = orderCount;
    }

    public long getPriceTicks() {
        return priceTicks;
    }

    public long getTotalQuantity() {
        return totalQuantity;
    }

    public int getOrderCount() {
        return orderCount;
    }

    @Override
    public boolean equals(Object o) {
        if (!(o instanceof PriceLevel)) {
            return false;
        }
        PriceLevel other = (PriceLevel) o;
        return priceTicks == other.priceTicks
                && totalQuantity == other.totalQuantity
                && orderCount == other.orderCount;
    }

    @Override
    public int hashCode() {
        return Objects.hash(priceTicks, totalQuantity, orderCount);
    }

    @Override
    public String toString() {
        return "PriceLevel{priceTicks=" + priceTicks + ", totalQuantity=" + totalQuantity
                + ", orderCount=" + orderCount + "}";
    }
}
