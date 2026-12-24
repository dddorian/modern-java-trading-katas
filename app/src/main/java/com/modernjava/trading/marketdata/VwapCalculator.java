package com.modernjava.trading.marketdata;

/**
 * Volume-weighted average price of the trades seen since the last reset. Called on the
 * market data thread for every trade, so it sits on the hot path.
 *
 * <p>Keeps two running primitive totals: O(1) per trade and per read, no allocation,
 * and constant memory. Not thread-safe: owned by the market data thread.
 */
public final class VwapCalculator {

    private long notionalTicks;
    private long volume;

    public void onTrade(long priceTicks, long quantity) {
        notionalTicks = Math.addExact(notionalTicks, Math.multiplyExact(priceTicks, quantity));
        volume += quantity;
    }

    /** VWAP in ticks, or {@code NaN} if there have been no trades. */
    public double vwap() {
        return volume == 0 ? Double.NaN : (double) notionalTicks / volume;
    }

    public long volume() {
        return volume;
    }

    public void reset() {
        notionalTicks = 0;
        volume = 0;
    }
}
