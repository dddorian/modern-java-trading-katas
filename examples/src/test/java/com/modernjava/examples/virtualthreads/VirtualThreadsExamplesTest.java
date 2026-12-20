package com.modernjava.examples.virtualthreads;

import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;

class VirtualThreadsExamplesTest {

    private static final Duration LATENCY = Duration.ofMillis(100);

    @Test
    void aSmallPlatformPoolQueuesBlockingCalls() throws Exception {
        try (ExecutorService pool = Executors.newFixedThreadPool(4)) {
            // 40 calls / 4 threads = 10 rounds of 100 ms
            assertThat(FanOut.blockingCalls(pool, 40, LATENCY)).isGreaterThanOrEqualTo(Duration.ofSeconds(1));
        }
    }

    @Test
    void virtualThreadsRunTenThousandBlockingCallsAtOnce() throws Exception {
        try (ExecutorService virtual = Executors.newVirtualThreadPerTaskExecutor()) {
            assertThat(FanOut.blockingCalls(virtual, 10_000, LATENCY)).isLessThan(Duration.ofSeconds(2));
        }
    }

    @Test
    void manyVirtualThreadsShareAFewCarrierThreads() throws Exception {
        Set<String> carriers = ConcurrentHashMap.newKeySet();
        try (ExecutorService virtual = Executors.newVirtualThreadPerTaskExecutor()) {
            for (int i = 0; i < 1_000; i++) {
                virtual.submit(() -> {
                    // toString of a virtual thread names its current carrier: VirtualThread[#22]/runnable@ForkJoinPool-1-worker-3
                    String name = Thread.currentThread().toString();
                    carriers.add(name.substring(name.indexOf('@') + 1));
                    return null;
                });
            }
        }
        assertThat(carriers.size()).isLessThanOrEqualTo(Runtime.getRuntime().availableProcessors());
    }

    @Test
    void threadBuilderCreatesNamedVirtualThreads() throws Exception {
        Thread thread = Thread.ofVirtual().name("venue-", 1).unstarted(() -> { });

        assertThat(thread.isVirtual()).isTrue();
        assertThat(thread.getName()).isEqualTo("venue-1");
        assertThat(thread.isDaemon()).isTrue();   // virtual threads are always daemon threads
    }

    @Test
    void synchronizedNoLongerPinsSinceJava24() throws Exception {
        int tasks = 200;
        List<SynchronizedCounter> counters = new ArrayList<>();
        long start = System.nanoTime();
        try (ExecutorService virtual = Executors.newVirtualThreadPerTaskExecutor()) {
            for (int i = 0; i < tasks; i++) {
                SynchronizedCounter counter = new SynchronizedCounter();
                counters.add(counter);
                virtual.submit(() -> {
                    counter.incrementSlowly(50);
                    return null;
                });
            }
        }
        Duration elapsed = Duration.ofNanos(System.nanoTime() - start);

        // Pinned (Java 21-23): 200 x 50 ms / carriers, so 2.5 s on 4 cores. Unpinned: about 50 ms.
        assertThat(elapsed).isLessThan(Duration.ofSeconds(1));
        assertThat(counters).allMatch(c -> c.count() == 1);
    }

    @Test
    void aSemaphoreLimitsConcurrencyInsteadOfAPool() throws Exception {
        LimitedVenue venue = new LimitedVenue(5);
        try (ExecutorService virtual = Executors.newVirtualThreadPerTaskExecutor()) {
            List<Future<Long>> quotes = new ArrayList<>();
            for (int i = 0; i < 50; i++) {
                quotes.add(virtual.submit(() -> venue.quote(10)));
            }
            for (Future<Long> quote : quotes) {
                assertThat(quote.get()).isEqualTo(100);
            }
        }
        assertThat(venue.maxInFlight()).isEqualTo(5);
    }

    @Test
    void threadLocalCachesAreRebuiltForEveryVirtualThread() throws Exception {
        AtomicInteger created = new AtomicInteger();
        ThreadLocal<StringBuilder> buffer = ThreadLocal.withInitial(() -> {
            created.incrementAndGet();
            return new StringBuilder(1024);
        });

        try (ExecutorService virtual = Executors.newVirtualThreadPerTaskExecutor()) {
            for (int i = 0; i < 1_000; i++) {
                virtual.submit(() -> buffer.get().setLength(0));
            }
        }

        // With a pool of 4 platform threads this would be 4. Here every task pays for a new buffer.
        assertThat(created.get()).isEqualTo(1_000);
    }
}
