package com.modernjava.trading.marketdata;

/** Keeps the latest mid price and the number of trades for each symbol. */
public final class MarketDataHandler {

    private final LastValueCache<String, Long> mids = new LastValueCache<>();
    private final LastValueCache<String, Long> tradeCounts = new LastValueCache<>();

    public void onQuote(String symbol, long bidTicks, long askTicks) {
        mids.put(symbol, (bidTicks + askTicks) / 2);
    }

    public void onTrade(String symbol) {
        tradeCounts.merge(symbol, 1L, Long::sum);
    }

    /** Latest mid price, or {@code null} if the symbol has not been quoted. */
    public Long midTicks(String symbol) {
        return mids.get(symbol).orElse(null);
    }

    public long tradeCount(String symbol) {
        return tradeCounts.get(symbol).orElse(0L);
    }
}
