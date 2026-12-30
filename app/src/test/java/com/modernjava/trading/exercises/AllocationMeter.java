package com.modernjava.trading.exercises;

import java.lang.management.ManagementFactory;

/**
 * Measures how many bytes the current thread allocates while running some code, using
 * HotSpot's per-thread allocation counter. See docs/13-memory-and-gc.md.
 */
final class AllocationMeter {

    private static final com.sun.management.ThreadMXBean THREADS =
            (com.sun.management.ThreadMXBean) ManagementFactory.getThreadMXBean();

    private AllocationMeter() {
    }

    /** Runs {@code work} once to warm up, then returns the bytes allocated by a second run. */
    static long bytesAllocatedBy(Runnable work) {
        work.run();
        THREADS.getCurrentThreadAllocatedBytes();   // the first call may allocate itself
        long before = THREADS.getCurrentThreadAllocatedBytes();
        work.run();
        return THREADS.getCurrentThreadAllocatedBytes() - before;
    }
}
