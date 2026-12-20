package com.modernjava.trading.quotes;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CancellationException;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

/**
 * Asks every venue for a quote in parallel and builds the best bid and offer from
 * those that answer within the timeout.
 *
 * <p>Java 11 style: a shared fixed thread pool, {@code invokeAll} with a timeout,
 * and the {@link RequestContext} copied onto each pool thread by hand.
 */
public final class QuoteAggregator implements AutoCloseable {

    private final List<VenueClient> venues;
    private final ExecutorService executor;
    private final boolean ownsExecutor;
    private final Duration timeout;
    private final AuditTrail audit;

    /** Uses the caller's executor, which the caller shuts down. */
    public QuoteAggregator(List<VenueClient> venues, ExecutorService executor, Duration timeout, AuditTrail audit) {
        this(venues, executor, false, timeout, audit);
    }

    private QuoteAggregator(List<VenueClient> venues, ExecutorService executor, boolean ownsExecutor,
                            Duration timeout, AuditTrail audit) {
        this.venues = new ArrayList<>(venues);
        this.executor = executor;
        this.ownsExecutor = ownsExecutor;
        this.timeout = timeout;
        this.audit = audit;
    }

    /**
     * The production setup: a pool with one thread per CPU core, owned by the
     * aggregator and shut down by {@link #close()}.
     */
    public static QuoteAggregator create(List<VenueClient> venues, Duration timeout, AuditTrail audit) {
        ExecutorService pool = Executors.newFixedThreadPool(Runtime.getRuntime().availableProcessors());
        return new QuoteAggregator(venues, pool, true, timeout, audit);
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

    /**
     * Asks every venue for a firm quote and takes the first one that confirms. The other
     * requests are no longer needed and should stop, so we are not committed at two venues.
     */
    public Quote firmQuote(String symbol) throws NoQuotesException, InterruptedException {
        RequestContext context = RequestContext.current();

        List<CompletableFuture<Quote>> futures = new ArrayList<>();
        for (VenueClient venue : venues) {
            futures.add(CompletableFuture.supplyAsync(() -> {
                RequestContext.set(context);
                try {
                    Quote quote = venue.fetchQuote(symbol);
                    audit.record(venue.name(), "FIRM");
                    return quote;
                } catch (VenueException e) {
                    throw new CompletionException(e);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    throw new CompletionException(e);
                } finally {
                    RequestContext.clear();
                }
            }, executor));
        }

        try {
            Object first = CompletableFuture.anyOf(futures.toArray(new CompletableFuture<?>[0]))
                    .get(timeout.toMillis(), TimeUnit.MILLISECONDS);
            for (CompletableFuture<Quote> future : futures) {
                future.cancel(true);
            }
            return (Quote) first;
        } catch (ExecutionException | TimeoutException e) {
            throw new NoQuotesException("No firm quote for " + symbol + ": " + e.getMessage());
        }
    }

    @Override
    public void close() {
        if (ownsExecutor) {
            executor.shutdownNow();
        }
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
