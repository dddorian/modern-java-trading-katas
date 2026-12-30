package com.modernjava.trading.book;

/**
 * Aggregated view of one price in the book: total quantity and number of orders.
 */
public record PriceLevel(long priceTicks, long totalQuantity, int orderCount) {
}

