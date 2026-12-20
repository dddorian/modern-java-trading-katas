package com.modernjava.trading.quotes;

import java.time.Duration;

/** A venue that answers with a fixed quote after a fixed delay, or fails. */
public final class SimulatedVenue implements VenueClient {

    private final String name;
    private final long bidTicks;
    private final long askTicks;
    private final long size;
    private final Duration latency;
    private final boolean failing;

    private SimulatedVenue(String name, long bidTicks, long askTicks, long size, Duration latency, boolean failing) {
        this.name = name;
        this.bidTicks = bidTicks;
        this.askTicks = askTicks;
        this.size = size;
        this.latency = latency;
        this.failing = failing;
    }

    public static SimulatedVenue quoting(String name, long bidTicks, long askTicks, long size, Duration latency) {
        return new SimulatedVenue(name, bidTicks, askTicks, size, latency, false);
    }

    public static SimulatedVenue failing(String name, Duration latency) {
        return new SimulatedVenue(name, 0, 0, 0, latency, true);
    }

    @Override
    public String name() {
        return name;
    }

    @Override
    public Quote fetchQuote(String symbol) throws VenueException, InterruptedException {
        Thread.sleep(latency.toMillis());
        if (failing) {
            throw new VenueException(name + " is unavailable");
        }
        return new Quote(name, symbol, bidTicks, size, askTicks, size);
    }
}
