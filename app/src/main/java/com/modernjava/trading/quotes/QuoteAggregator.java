package com.modernjava.trading.quotes;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CancellationException;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

/**
 * Asks every venue for a quote in parallel and builds the best bid and offer from
 * those that answer within the timeout.
 *
 * <p>Java 11 style: a shared fixed thread pool, {@code invokeAll} with a timeout,
 * and the {@link RequestContext} copied onto each pool thread by hand.
 */
public final class QuoteAggregator {

    private final List<VenueClient> venues;
    private final ExecutorService executor;
    private final Duration timeout;
    private final AuditTrail audit;

    public QuoteAggregator(List<VenueClient> venues, ExecutorService executor, Duration timeout, AuditTrail audit) {
        this.venues = new ArrayList<>(venues);
        this.executor = executor;
        this.timeout = timeout;
        this.audit = audit;
    }

    /** Must be called with a {@link RequestContext} set on the calling thread. */
    public AggregatedQuote aggregate(String symbol) throws NoQuotesException, InterruptedException {
        RequestContext context = RequestContext.current();

        List<Callable<Quote>> tasks = new ArrayList<>();
        for (VenueClient venue : venues) {
            tasks.add(() -> {
                RequestContext.set(context);
                try {
                    Quote quote = venue.fetchQuote(symbol);
                    audit.record(venue.name(), "OK");
                    return quote;
                } catch (VenueException e) {
                    audit.record(venue.name(), "FAILED");
                    throw e;
                } finally {
                    RequestContext.clear();
                }
            });
        }

        List<Future<Quote>> futures = executor.invokeAll(tasks, timeout.toMillis(), TimeUnit.MILLISECONDS);

        List<Quote> quotes = new ArrayList<>();
        for (int i = 0; i < futures.size(); i++) {
            try {
                quotes.add(futures.get(i).get());
            } catch (CancellationException e) {
                audit.record(venues.get(i).name(), "TIMEOUT");
            } catch (ExecutionException e) {
                // already recorded as FAILED by the task
            }
        }
        return best(symbol, quotes);
    }

    private static AggregatedQuote best(String symbol, List<Quote> quotes) throws NoQuotesException {
        if (quotes.isEmpty()) {
            throw new NoQuotesException("No venue quoted " + symbol + " in time");
        }
        Quote bestBid = quotes.get(0);
        Quote bestAsk = quotes.get(0);
        List<String> responded = new ArrayList<>();
        for (Quote quote : quotes) {
            responded.add(quote.getVenue());
            if (quote.getBidTicks() > bestBid.getBidTicks()) {
                bestBid = quote;
            }
            if (quote.getAskTicks() < bestAsk.getAskTicks()) {
                bestAsk = quote;
            }
        }
        return new AggregatedQuote(symbol, bestBid.getBidTicks(), bestBid.getVenue(),
                bestAsk.getAskTicks(), bestAsk.getVenue(), responded);
    }
}
