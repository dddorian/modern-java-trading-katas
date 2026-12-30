package com.modernjava.benchmarks;

import org.openjdk.jmh.annotations.Benchmark;
import org.openjdk.jmh.annotations.BenchmarkMode;
import org.openjdk.jmh.annotations.Fork;
import org.openjdk.jmh.annotations.Level;
import org.openjdk.jmh.annotations.Measurement;
import org.openjdk.jmh.annotations.Mode;
import org.openjdk.jmh.annotations.OutputTimeUnit;
import org.openjdk.jmh.annotations.Param;
import org.openjdk.jmh.annotations.Scope;
import org.openjdk.jmh.annotations.Setup;
import org.openjdk.jmh.annotations.State;
import org.openjdk.jmh.annotations.TearDown;
import org.openjdk.jmh.annotations.Warmup;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

/**
 * Fans out {@code venues} blocking calls of 1 ms each and waits for all of them,
 * like the quote aggregator. Compare a CPU-sized platform pool with virtual threads.
 *
 * <p>Expect the platform pool to scale with venues / cores, and virtual threads to
 * stay close to 1 ms until scheduling overhead shows.
 */
@State(Scope.Benchmark)
@BenchmarkMode(Mode.AverageTime)
@OutputTimeUnit(TimeUnit.MILLISECONDS)
@Warmup(iterations = 3, time = 1)
@Measurement(iterations = 5, time = 1)
@Fork(value = 1, jvmArgsAppend = "--enable-preview")
public class FanOutBenchmark {

    @Param({"10", "100", "1000"})
    int venues;

    @Param({"platform", "virtual"})
    String threads;

    private ExecutorService executor;

    @Setup(Level.Trial)
    public void setUp() {
        executor = threads.equals("virtual")
                ? Executors.newVirtualThreadPerTaskExecutor()
                : Executors.newFixedThreadPool(Runtime.getRuntime().availableProcessors());
    }

    @TearDown(Level.Trial)
    public void tearDown() {
        executor.close();
    }

    @Benchmark
    public int fanOut() throws Exception {
        List<Future<Integer>> calls = new ArrayList<>(venues);
        for (int i = 0; i < venues; i++) {
            int venue = i;
            calls.add(executor.submit(() -> {
                Thread.sleep(1);   // stands in for a 1 ms network round trip
                return venue;
            }));
        }
        int sum = 0;
        for (Future<Integer> call : calls) {
            sum += call.get();
        }
        return sum;   // returned, so JMH consumes it and the work can't be optimised away
    }
}
