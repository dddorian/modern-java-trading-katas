package com.modernjava.trading.marketdata;

import java.util.ArrayList;
import java.util.List;

/**
 * Volume-weighted average price of the trades seen since the last reset. Called on the
 * market data thread for every trade, so it sits on the hot path.
 *
 * <p>Java 11 style: keeps every trade in boxed lists and recomputes on demand.
 */
public final class VwapCalculator {

    private final List<Long> prices = new ArrayList<>();
    private final List<Long> quantities = new ArrayList<>();

    public void onTrade(long priceTicks, long quantity) {
        prices.add(priceTicks);
        quantities.add(quantity);
    }

    /** VWAP in ticks, or {@code NaN} if there have been no trades. */
    public double vwap() {
        if (prices.isEmpty()) {
            return Double.NaN;
        }
        long notional = 0;
        long volume = 0;
        for (int i = 0; i < prices.size(); i++) {
            notional += prices.get(i) * quantities.get(i);
            volume += quantities.get(i);
        }
        return notional / volume;
    }

    public long volume() {
        long volume = 0;
        for (Long quantity : quantities) {
            volume += quantity;
        }
        return volume;
    }

    public void reset() {
        prices.clear();
        quantities.clear();
    }
}
