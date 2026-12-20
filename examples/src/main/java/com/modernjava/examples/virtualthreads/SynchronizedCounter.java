package com.modernjava.examples.virtualthreads;

/**
 * Blocks while holding a monitor. On Java 21 to 23 this pinned the virtual thread to
 * its carrier for the whole sleep. Since Java 24 (JEP 491) the virtual thread unmounts
 * as usual.
 */
public final class SynchronizedCounter {

    private long count;

    public synchronized void incrementSlowly(long millis) throws InterruptedException {
        Thread.sleep(millis);   // blocking inside synchronized
        count++;
    }

    public synchronized long count() {
        return count;
    }
}
