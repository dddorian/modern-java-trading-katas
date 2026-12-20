package com.modernjava.examples.virtualthreads;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Future;

/** Runs the same blocking calls on whatever executor it is given, and times them. */
public final class FanOut {

    private FanOut() {
    }

    /** Submits {@code count} calls that each block for {@code latency}, waits for all, returns elapsed time. */
    public static Duration blockingCalls(ExecutorService executor, int count, Duration latency) throws Exception {
        long start = System.nanoTime();
        List<Future<?>> futures = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            Callable<Void> call = () -> {
                Thread.sleep(latency);   // stands in for a network call
                return null;
            };
            futures.add(executor.submit(call));
        }
        for (Future<?> future : futures) {
            future.get();
        }
        return Duration.ofNanos(System.nanoTime() - start);
    }
}
