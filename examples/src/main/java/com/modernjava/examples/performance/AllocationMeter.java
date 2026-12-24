package com.modernjava.examples.performance;

import java.lang.management.ManagementFactory;

/**
 * Measures the bytes the current thread allocates while running some code, using
 * HotSpot's per-thread allocation counter ({@code com.sun.management.ThreadMXBean}).
 *
 * <p>Good enough for unit tests that guard an allocation-free hot path. For precise
 * numbers use JMH with {@code -prof gc}, which reports {@code gc.alloc.rate.norm}.
 */
public final class AllocationMeter {

    private static final com.sun.management.ThreadMXBean THREADS =
            (com.sun.management.ThreadMXBean) ManagementFactory.getThreadMXBean();

    private AllocationMeter() {
    }

    /** Runs {@code work} once to warm up, then returns the bytes allocated by a second run. */
    public static long bytesAllocatedBy(Runnable work) {
        work.run();
        THREADS.getCurrentThreadAllocatedBytes();   // the first call may allocate itself
        long before = THREADS.getCurrentThreadAllocatedBytes();
        work.run();
        return THREADS.getCurrentThreadAllocatedBytes() - before;
    }
}
