package com.modernjava.trading.quotes;

import java.util.Objects;

/** A two-sided price from one venue. */
public final class Quote {

    private final String venue;
    private final String symbol;
    private final long bidTicks;
    private final long bidSize;
    private final long askTicks;
    private final long askSize;

    public Quote(String venue, String symbol, long bidTicks, long bidSize, long askTicks, long askSize) {
        this.venue = Objects.requireNonNull(venue, "venue");
        this.symbol = Objects.requireNonNull(symbol, "symbol");
        this.bidTicks = bidTicks;
        this.bidSize = bidSize;
        this.askTicks = askTicks;
        this.askSize = askSize;
    }

    public String getVenue() {
        return venue;
    }

    public String getSymbol() {
        return symbol;
    }

    public long getBidTicks() {
        return bidTicks;
    }

    public long getBidSize() {
        return bidSize;
    }

    public long getAskTicks() {
        return askTicks;
    }

    public long getAskSize() {
        return askSize;
    }

    @Override
    public boolean equals(Object o) {
        if (!(o instanceof Quote)) {
            return false;
        }
        Quote other = (Quote) o;
        return bidTicks == other.bidTicks && bidSize == other.bidSize
                && askTicks == other.askTicks && askSize == other.askSize
                && venue.equals(other.venue) && symbol.equals(other.symbol);
    }

    @Override
    public int hashCode() {
        return Objects.hash(venue, symbol, bidTicks, bidSize, askTicks, askSize);
    }

    @Override
    public String toString() {
        return "Quote{venue=" + venue + ", symbol=" + symbol + ", bid=" + bidSize + "@" + bidTicks
                + ", ask=" + askSize + "@" + askTicks + "}";
    }
}
