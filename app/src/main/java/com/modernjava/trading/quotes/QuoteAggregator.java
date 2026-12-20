package com.modernjava.trading.quotes;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.StructuredTaskScope;
import java.util.concurrent.StructuredTaskScope.Joiner;
import java.util.concurrent.StructuredTaskScope.Subtask;

/**
 * Asks every venue for a quote in parallel and builds the best bid and offer from
 * those that answer within the timeout.
 *
 * <p>Each request opens a {@link StructuredTaskScope}: venue calls are forked as
 * virtual threads, and none of them outlives the method that started it, whether it
 * succeeds, fails, times out or is interrupted.
 */
public final class QuoteAggregator implements AutoCloseable {

    private final List<VenueClient> venues;
    private final Duration timeout;
    private final AuditTrail audit;

    public QuoteAggregator(List<VenueClient> venues, Duration timeout, AuditTrail audit) {
        this.venues = List.copyOf(venues);
        this.timeout = timeout;
        this.audit = audit;
    }

    public static QuoteAggregator create(List<VenueClient> venues, Duration timeout, AuditTrail audit) {
        return new QuoteAggregator(venues, timeout, audit);
    }

    /** Must be called with a {@link RequestContext} set on the calling thread. */
    public AggregatedQuote aggregate(String symbol) throws NoQuotesException, InterruptedException {
        RequestContext context = RequestContext.current();

        List<Subtask<Quote>> calls = new ArrayList<>();
        try (var scope = StructuredTaskScope.open(Joiner.<Quote>awaitAll(), cf -> cf.withTimeout(timeout))) {
            for (VenueClient venue : venues) {
                calls.add(scope.fork(() -> callVenue(context, venue, symbol, "OK")));
            }
            try {
                scope.join();
            } catch (StructuredTaskScope.TimeoutException e) {
                // Use whatever arrived in time. Closing the scope interrupts the rest.
            }
        }

        List<Quote> quotes = new ArrayList<>();
        for (int i = 0; i < calls.size(); i++) {
            Subtask<Quote> call = calls.get(i);
            switch (call.state()) {
                case SUCCESS -> quotes.add(call.get());
                case UNAVAILABLE -> audit.record(venues.get(i).name(), "TIMEOUT");
                case FAILED -> { } // already recorded as FAILED by the call itself
            }
        }
        return best(symbol, quotes);
    }

    /**
     * Asks every venue for a firm quote and takes the first one that confirms. As soon
     * as one succeeds the scope is cancelled, so the other calls are interrupted before
     * this method returns.
     */
    public Quote firmQuote(String symbol) throws NoQuotesException, InterruptedException {
        RequestContext context = RequestContext.current();

        try (var scope = StructuredTaskScope.open(Joiner.<Quote>anySuccessfulResultOrThrow(),
                cf -> cf.withTimeout(timeout))) {
            for (VenueClient venue : venues) {
                scope.fork(() -> callVenue(context, venue, symbol, "FIRM"));
            }
            return scope.join();
        } catch (StructuredTaskScope.FailedException e) {
            throw new NoQuotesException("No firm quote for " + symbol + ": every venue failed");
        } catch (StructuredTaskScope.TimeoutException e) {
            throw new NoQuotesException("No firm quote for " + symbol + " within " + timeout);
        }
    }

    /** Nothing to release: each request's threads end with its scope. */
    @Override
    public void close() {
    }

    private Quote callVenue(RequestContext context, VenueClient venue, String symbol, String outcome)
            throws VenueException, InterruptedException {
        RequestContext.set(context);
        try {
            Quote quote = venue.fetchQuote(symbol);
            audit.record(venue.name(), outcome);
            return quote;
        } catch (VenueException e) {
            audit.record(venue.name(), "FAILED");
            throw e;
        } finally {
            RequestContext.clear();
        }
    }

    private static AggregatedQuote best(String symbol, List<Quote> quotes) throws NoQuotesException {
        if (quotes.isEmpty()) {
            throw new NoQuotesException("No venue quoted " + symbol + " in time");
        }
        Quote bestBid = quotes.getFirst();
        Quote bestAsk = quotes.getFirst();
        List<String> responded = new ArrayList<>();
        for (Quote quote : quotes) {
            responded.add(quote.venue());
            if (quote.bidTicks() > bestBid.bidTicks()) {
                bestBid = quote;
            }
            if (quote.askTicks() < bestAsk.askTicks()) {
                bestAsk = quote;
            }
        }
        return new AggregatedQuote(symbol, bestBid.bidTicks(), bestBid.venue(),
                bestAsk.askTicks(), bestAsk.venue(), responded);
    }
}
