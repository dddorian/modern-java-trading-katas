package com.modernjava.trading.quotes;

import java.util.Objects;

/**
 * A two-sided price from one venue.
 */

public record Quote(String venue, String symbol, long bidTicks, long bidSize, long askTicks, long askSize) {
    public Quote {
        Objects.requireNonNull(venue, "venue");
        Objects.requireNonNull(symbol, "symbol");

    }
}

