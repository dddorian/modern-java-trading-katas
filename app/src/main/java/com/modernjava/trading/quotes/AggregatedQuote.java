package com.modernjava.trading.quotes;

import java.util.List;
import java.util.Objects;

/**
 * Best bid and best offer across the venues that answered in time.
 */
public record AggregatedQuote(String symbol, long bestBidTicks, String bestBidVenue, long bestAskTicks,
                              String bestAskVenue, List<String> respondedVenues) {
    public AggregatedQuote {
        Objects.requireNonNull(symbol, "symbol");
        Objects.requireNonNull(bestBidVenue, "bestBidVenue");
        Objects.requireNonNull(bestAskVenue, "bestAskVenue");
        respondedVenues = List.copyOf(respondedVenues);
    }
}


