package com.modernjava.examples.virtualthreads;

import java.util.concurrent.Semaphore;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * With virtual threads you stop using a pool's size to limit concurrency. If a venue
 * allows only N open requests, say so directly with a Semaphore.
 */
public final class LimitedVenue {

    private final Semaphore permits;
    private final AtomicInteger inFlight = new AtomicInteger();
    private final AtomicInteger maxInFlight = new AtomicInteger();

    public LimitedVenue(int maxConcurrentRequests) {
        this.permits = new Semaphore(maxConcurrentRequests);
    }

    public long quote(long latencyMillis) throws InterruptedException {
        permits.acquire();
        try {
            int now = inFlight.incrementAndGet();
            maxInFlight.accumulateAndGet(now, Math::max);
            Thread.sleep(latencyMillis);
            return 100;
        } finally {
            inFlight.decrementAndGet();
            permits.release();
        }
    }

    public int maxInFlight() {
        return maxInFlight.get();
    }
}
