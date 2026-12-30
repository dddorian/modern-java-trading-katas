package com.modernjava.trading.marketdata;

/** Keeps the latest mid price and the number of trades for each symbol. */
public final class MarketDataHandler {

    private final LastValueCache mids = new LastValueCache();
    private final LastValueCache tradeCounts = new LastValueCache();

    public void onQuote(String symbol, long bidTicks, long askTicks) {
        mids.put(symbol, Long.valueOf((bidTicks + askTicks) / 2));
    }

    public void onTrade(String symbol) {
        Integer count = (Integer) tradeCounts.get(symbol);
        tradeCounts.put(symbol, count == null ? 1 : count + 1);
    }

    /** Latest mid price, or {@code null} if the symbol has not been quoted. */
    public Long midTicks(String symbol) {
        return (Long) mids.get(symbol);
    }

    public long tradeCount(String symbol) {
        Long count = (Long) tradeCounts.get(symbol);
        return count == null ? 0 : count;
    }
}
