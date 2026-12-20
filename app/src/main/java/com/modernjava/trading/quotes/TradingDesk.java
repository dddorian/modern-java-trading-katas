package com.modernjava.trading.quotes;

import java.util.concurrent.atomic.AtomicLong;

/**
 * Entry point for traders' quote requests. Each request gets a correlation id and
 * runs with a {@link RequestContext}, so audit entries say who asked.
 */
public final class TradingDesk {

    private final QuoteAggregator aggregator;
    private final AtomicLong nextRequest = new AtomicLong(1);

    public TradingDesk(QuoteAggregator aggregator) {
        this.aggregator = aggregator;
    }

    public AggregatedQuote requestQuote(String traderId, String symbol) throws NoQuotesException, InterruptedException {
        RequestContext.set(new RequestContext(traderId, "req-" + nextRequest.getAndIncrement()));
        AggregatedQuote quote = aggregator.aggregate(symbol);
        RequestContext.clear();
        return quote;
    }
}
