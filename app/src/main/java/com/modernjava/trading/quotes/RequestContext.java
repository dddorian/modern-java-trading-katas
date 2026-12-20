package com.modernjava.trading.quotes;

import java.util.Objects;
import java.util.concurrent.Callable;

/**
 * Who asked for the current piece of work, carried implicitly through the call stack.
 *
 * <p>Java 11 style: a mutable ThreadLocal. Callers must remember to clear it, and it
 * does not follow work handed to another thread unless copied across by hand.
 */
public final class RequestContext {

    private static final ThreadLocal<RequestContext> CURRENT = new ThreadLocal<>();

    private final String traderId;
    private final String correlationId;

    public RequestContext(String traderId, String correlationId) {
        this.traderId = Objects.requireNonNull(traderId, "traderId");
        this.correlationId = Objects.requireNonNull(correlationId, "correlationId");
    }

    public String getTraderId() {
        return traderId;
    }

    public String getCorrelationId() {
        return correlationId;
    }

    /**
     * Runs {@code work} with {@code context} as the current request context, then puts
     * back whatever was there before.
     */
    public static <T> T callAs(RequestContext context, Callable<T> work) throws Exception {
        RequestContext previous = CURRENT.get();
        CURRENT.set(context);
        try {
            return work.call();
        } finally {
            if (previous == null) {
                CURRENT.remove();
            } else {
                CURRENT.set(previous);
            }
        }
    }

    public static void set(RequestContext context) {
        CURRENT.set(context);
    }

    public static void clear() {
        CURRENT.remove();
    }

    public static RequestContext current() {
        RequestContext context = CURRENT.get();
        if (context == null) {
            throw new IllegalStateException("No request context on thread " + Thread.currentThread().getName());
        }
        return context;
    }

    public static boolean isSet() {
        return CURRENT.get() != null;
    }
}
