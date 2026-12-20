package com.modernjava.trading.events;

/**
 * Totals for a list of order events, shown at the bottom of the blotter.
 *
 * @param removedQuantity quantity taken out of the book without trading,
 *                        whether cancelled or expired
 */
public record ActivitySummary(int acceptedOrders, int rejectedOrders, long tradedQuantity,
                              long tradedNotionalTicks, long removedQuantity) {

    static final ActivitySummary EMPTY = new ActivitySummary(0, 0, 0, 0, 0);

    ActivitySummary plus(ActivitySummary other) {
        return new ActivitySummary(
                acceptedOrders + other.acceptedOrders,
                rejectedOrders + other.rejectedOrders,
                tradedQuantity + other.tradedQuantity,
                tradedNotionalTicks + other.tradedNotionalTicks,
                removedQuantity + other.removedQuantity);
    }
}
