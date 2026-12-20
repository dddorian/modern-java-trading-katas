package com.modernjava.trading.quotes;

import java.util.Objects;

/**
 * Who asked for the current piece of work, carried implicitly through the call stack.
 *
 * <p>Held in a {@link ScopedValue}: it is bound for exactly the duration of
 * {@link #callAs}, can't be changed or leaked afterwards, and is inherited by
 * subtasks forked in a {@link java.util.concurrent.StructuredTaskScope}.
 */
public final class RequestContext {

    private static final ScopedValue<RequestContext> CURRENT = ScopedValue.newInstance();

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

    /** Runs {@code work} with {@code context} bound as the current request context. */
    public static <T, X extends Throwable> T callAs(RequestContext context, ScopedValue.CallableOp<T, X> work) throws X {
        return ScopedValue.where(CURRENT, context).call(work);
    }

    public static RequestContext current() {
        return CURRENT.orElseThrow(() ->
                new IllegalStateException("No request context on thread " + Thread.currentThread().getName()));
    }

    public static boolean isSet() {
        return CURRENT.isBound();
    }
}
