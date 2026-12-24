package com.modernjava.benchmarks;

import org.openjdk.jmh.annotations.Benchmark;
import org.openjdk.jmh.annotations.BenchmarkMode;
import org.openjdk.jmh.annotations.Fork;
import org.openjdk.jmh.annotations.Measurement;
import org.openjdk.jmh.annotations.Mode;
import org.openjdk.jmh.annotations.OutputTimeUnit;
import org.openjdk.jmh.annotations.Scope;
import org.openjdk.jmh.annotations.Setup;
import org.openjdk.jmh.annotations.State;
import org.openjdk.jmh.annotations.Warmup;

import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.TimeUnit;

/**
 * Updating a per-instrument volume: a generic {@code Map<String, Long>} (boxing and
 * hashing on every update) versus a primitive {@code long[]} indexed by instrument id.
 *
 * <p>Run with {@code -prof gc} and compare {@code gc.alloc.rate.norm}: bytes allocated
 * per operation.
 */
@State(Scope.Thread)
@BenchmarkMode(Mode.AverageTime)
@OutputTimeUnit(TimeUnit.NANOSECONDS)
@Warmup(iterations = 3, time = 1)
@Measurement(iterations = 5, time = 1)
@Fork(value = 1, jvmArgsAppend = "--enable-preview")
public class BoxingBenchmark {

    private static final String[] SYMBOLS = {"VOD.L", "BARC.L", "LLOY.L", "BT.L", "HSBA.L", "AZN.L", "SHEL.L", "BP.L"};

    private final Map<String, Long> boxedVolumes = new HashMap<>();
    private final long[] primitiveVolumes = new long[SYMBOLS.length];
    private int next;

    @Setup
    public void setUp() {
        for (String symbol : SYMBOLS) {
            boxedVolumes.put(symbol, 0L);
        }
    }

    @Benchmark
    public long boxedMap() {
        int i = next++ & 7;
        return boxedVolumes.merge(SYMBOLS[i], 1_000L, Long::sum);   // a new Long once values pass 127
    }

    @Benchmark
    public long primitiveArray() {
        int i = next++ & 7;
        return primitiveVolumes[i] += 1_000L;
    }
}
