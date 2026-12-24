package com.modernjava.benchmarks;

import org.openjdk.jmh.annotations.Benchmark;
import org.openjdk.jmh.annotations.BenchmarkMode;
import org.openjdk.jmh.annotations.Fork;
import org.openjdk.jmh.annotations.Measurement;
import org.openjdk.jmh.annotations.Mode;
import org.openjdk.jmh.annotations.OutputTimeUnit;
import org.openjdk.jmh.annotations.Scope;
import org.openjdk.jmh.annotations.State;
import org.openjdk.jmh.annotations.Warmup;
import org.openjdk.jmh.infra.Blackhole;

import java.util.concurrent.TimeUnit;

/**
 * Allocates small market data objects with standard and with compact object headers
 * (JEP 519, Java 25). Run with {@code -prof gc} and compare {@code gc.alloc.rate.norm},
 * the bytes allocated per operation.
 *
 * <p>Objects are padded to 8 bytes, so the saving depends on the fields:
 * <ul>
 *   <li>{@code Price(long)}: 12-byte header + 8 = 20, padded to 24. Compact: 8 + 8 = 16.</li>
 *   <li>{@code Tick(long, long)}: 12 + 16 = 28, padded to 32. Compact: 8 + 16 = 24.</li>
 * </ul>
 * Expect about 56 bytes per operation with standard headers and 40 with compact headers.
 */
@State(Scope.Thread)
@BenchmarkMode(Mode.AverageTime)
@OutputTimeUnit(TimeUnit.NANOSECONDS)
@Warmup(iterations = 3, time = 1)
@Measurement(iterations = 5, time = 1)
public class ObjectHeaderBenchmark {

    record Price(long ticks) {
    }

    record Tick(long instrumentId, long priceTicks) {
    }

    @Benchmark
    @Fork(value = 1, jvmArgsAppend = {"--enable-preview", "-XX:-UseCompactObjectHeaders"})
    public void standardHeaders(Blackhole bh) {
        allocate(bh);
    }

    @Benchmark
    @Fork(value = 1, jvmArgsAppend = {"--enable-preview", "-XX:+UseCompactObjectHeaders"})
    public void compactHeaders(Blackhole bh) {
        allocate(bh);
    }

    private static void allocate(Blackhole bh) {
        // Blackhole.consume makes the objects escape, so the JIT can't scalar-replace them
        bh.consume(new Price(101_250));
        bh.consume(new Tick(7, 101_250));
    }
}
