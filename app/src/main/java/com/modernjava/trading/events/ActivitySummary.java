package com.modernjava.trading.events;

import java.util.Objects;

/** Totals for a list of order events, shown at the bottom of the blotter. */
public final class ActivitySummary {

    private final int acceptedOrders;
    private final int rejectedOrders;
    private final long tradedQuantity;
    private final long tradedNotionalTicks;
    private final long removedQuantity;

    /**
     * @param removedQuantity quantity taken out of the book without trading,
     *                        whether cancelled or expired
     */
    public ActivitySummary(int acceptedOrders, int rejectedOrders, long tradedQuantity,
                           long tradedNotionalTicks, long removedQuantity) {
        this.acceptedOrders = acceptedOrders;
        this.rejectedOrders = rejectedOrders;
        this.tradedQuantity = tradedQuantity;
        this.tradedNotionalTicks = tradedNotionalTicks;
        this.removedQuantity = removedQuantity;
    }

    public int getAcceptedOrders() {
        return acceptedOrders;
    }

    public int getRejectedOrders() {
        return rejectedOrders;
    }

    public long getTradedQuantity() {
        return tradedQuantity;
    }

    public long getTradedNotionalTicks() {
        return tradedNotionalTicks;
    }

    public long getRemovedQuantity() {
        return removedQuantity;
    }

    @Override
    public boolean equals(Object o) {
        if (!(o instanceof ActivitySummary)) {
            return false;
        }
        ActivitySummary other = (ActivitySummary) o;
        return acceptedOrders == other.acceptedOrders
                && rejectedOrders == other.rejectedOrders
                && tradedQuantity == other.tradedQuantity
                && tradedNotionalTicks == other.tradedNotionalTicks
                && removedQuantity == other.removedQuantity;
    }

    @Override
    public int hashCode() {
        return Objects.hash(acceptedOrders, rejectedOrders, tradedQuantity, tradedNotionalTicks, removedQuantity);
    }

    @Override
    public String toString() {
        return "ActivitySummary{accepted=" + acceptedOrders + ", rejected=" + rejectedOrders
                + ", tradedQuantity=" + tradedQuantity + ", tradedNotionalTicks=" + tradedNotionalTicks
                + ", removedQuantity=" + removedQuantity + "}";
    }
}
