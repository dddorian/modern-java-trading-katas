package com.modernjava.trading.quotes;

import java.util.Collections;
import java.util.List;
import java.util.Objects;

/** Best bid and best offer across the venues that answered in time. */
public final class AggregatedQuote {

    private final String symbol;
    private final long bestBidTicks;
    private final String bestBidVenue;
    private final long bestAskTicks;
    private final String bestAskVenue;
    private final List<String> respondedVenues;

    public AggregatedQuote(String symbol, long bestBidTicks, String bestBidVenue,
                           long bestAskTicks, String bestAskVenue, List<String> respondedVenues) {
        this.symbol = Objects.requireNonNull(symbol, "symbol");
        this.bestBidTicks = bestBidTicks;
        this.bestBidVenue = Objects.requireNonNull(bestBidVenue, "bestBidVenue");
        this.bestAskTicks = bestAskTicks;
        this.bestAskVenue = Objects.requireNonNull(bestAskVenue, "bestAskVenue");
        this.respondedVenues = Collections.unmodifiableList(respondedVenues);
    }

    public String getSymbol() {
        return symbol;
    }

    public long getBestBidTicks() {
        return bestBidTicks;
    }

    public String getBestBidVenue() {
        return bestBidVenue;
    }

    public long getBestAskTicks() {
        return bestAskTicks;
    }

    public String getBestAskVenue() {
        return bestAskVenue;
    }

    public List<String> getRespondedVenues() {
        return respondedVenues;
    }

    @Override
    public String toString() {
        return "AggregatedQuote{symbol=" + symbol + ", bid=" + bestBidTicks + "@" + bestBidVenue
                + ", ask=" + bestAskTicks + "@" + bestAskVenue + ", responded=" + respondedVenues + "}";
    }
}
