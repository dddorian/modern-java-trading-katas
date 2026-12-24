# 12 · Measuring performance: JMH, latency and percentiles

**Tools:** [JMH](https://github.com/openjdk/jmh) 1.37, JDK Flight Recorder · **Exercise:** `E13LatencyHistogramTest`
**Benchmarks:** [`benchmarks/`](../benchmarks/src/main/java/com/modernjava/benchmarks) ·
**Examples:** [`Percentiles`](../examples/src/main/java/com/modernjava/examples/performance/Percentiles.java) and
[`PerformanceExamplesTest`](../examples/src/test/java/com/modernjava/examples/performance/PerformanceExamplesTest.java)

## Why it matters

Every earlier note had a "performance notes" section. This note shows how to check those
claims yourself, because performance intuition about the JVM is wrong surprisingly often.
While writing this course, a quick run of `DispatchBenchmark` showed the pattern-matching
`switch` running *slower* than a hand-written `instanceof` chain once four event types were
mixed. Note 02 originally said they were equal, and the measurement corrected it.

## Why `System.nanoTime()` loops lie

A hand-rolled timing loop on the JVM measures some mix of the following:

- **Interpreter and JIT warm-up.** Code runs interpreted, then C1-compiled, then C2-compiled.
- **Dead-code elimination.** If the result isn't used, C2 may delete the computation entirely.
- **Constant folding.** Inputs known at compile time get precomputed.
- **Loop optimisations** (unrolling, hoisting) that don't happen in the real call pattern.
- **GC pauses and on-stack replacement** at unpredictable points.
- **Profile pollution.** Benchmarking A then B in one JVM can make B look worse.

JMH handles all of these: it forks fresh JVMs, warms up, consumes results, and reports
error bars.

## JMH essentials

```java
@State(Scope.Benchmark)                       // fields shared by all benchmark threads
@BenchmarkMode(Mode.AverageTime)              // or Throughput, SampleTime, SingleShotTime
@OutputTimeUnit(TimeUnit.NANOSECONDS)
@Warmup(iterations = 3, time = 1)
@Measurement(iterations = 5, time = 1)
@Fork(value = 1, jvmArgsAppend = "--enable-preview")
public class DispatchBenchmark {

    @Param({"1", "4"}) int types;              // run once per value

    @Setup public void setUp() { ... }         // not timed

    @Benchmark
    public long patternSwitch() {
        long total = 0;
        for (Event e : events) total += switch (e) { ... };
        return total;                          // returned values are consumed: no dead-code elimination
    }
}
```

**Rules:**

1. **Return the result, or pass it to a `Blackhole`** (`bh.consume(x)`). Otherwise the JIT may
   remove the work.
2. **Read inputs from `@State` fields**, not constants, to prevent constant folding.
3. **Use `@Fork` of at least 1**, never 0, so each benchmark gets a clean JVM. Use more forks
   for publishable numbers.
4. **Measure what production does.** A monomorphic benchmark (`types = 1`) and a megamorphic
   one (`types = 4`) give very different answers. Know which one your hot path is.
5. **Use profilers:** `-prof gc` gives allocation per operation (`gc.alloc.rate.norm`),
   `-prof perfasm` (Linux, needs hsdis) shows the generated assembly, and `-prof stack`
   samples stacks.
6. **Treat numbers as relative, on one machine.** Report the error, the JDK, the flags and the hardware.

## Running the course benchmarks

```sh
./mvnw -pl benchmarks package -DskipTests
java --enable-preview -jar benchmarks/target/benchmarks.jar -l                          # list
java --enable-preview -jar benchmarks/target/benchmarks.jar FanOut                      # one class
java --enable-preview -jar benchmarks/target/benchmarks.jar Boxing -prof gc             # with allocation
java --enable-preview -jar benchmarks/target/benchmarks.jar Dispatch -p types=4 -f 3    # a parameter, 3 forks
```

| Benchmark | Question it answers |
|-----------|---------------------|
| `FanOutBenchmark` | How do a CPU-sized platform pool and virtual threads compare for 10, 100 and 1,000 blocking 1 ms calls? (Note 06) |
| `DispatchBenchmark` | Pattern switch, `instanceof` chain or virtual method, with one or four event types? (Note 02) |
| `BoxingBenchmark` | What does `Map<String, Long>` cost compared with `long[]`, in time and bytes per update? (Notes 09 and 13) |
| `ObjectHeaderBenchmark` | How many bytes do compact object headers save on small records? (Note 13) |

Indicative numbers from one short run on a 4-core cloud VM with JDK 25 (one iteration, so
not publishable). Run them yourself:

| Benchmark | Result |
|-----------|--------|
| Fan-out, 100 venues | platform pool 28.8 ms, virtual threads 1.3 ms |
| Dispatch, 4 types, per event | `instanceof` 1.5 ns, pattern switch 3.2 ns, virtual method 9.1 ns |
| Boxing, per update | `HashMap` merge 19.5 ns and 48 B, `long[]` 1.2 ns and 0 B |
| Object headers, `Price` + `Tick` | standard 56 B, compact 40 B |

## Latency: measure the distribution, not the mean

For an order path, the **mean hides the tail**. If 99% of orders take 10 µs and 1% hit a
5 ms GC pause, the mean is about 60 µs and p99 is 10 µs. Both look fine. p99.9 shows 5 ms,
and that is what your clients feel. The `theMeanHidesTheTail` example test computes exactly this.

- Report **p50, p99, p99.9 and max**, over a defined window.
- **Nearest-rank percentile:** sort the samples, then take the value at rank
  `ceil(p / 100 × n)`, counting from 1. p100 is the maximum.
- **Coordinated omission:** a load generator that waits for each response before sending the
  next request stops sending during a stall, so it under-records the stall. Generate load at
  a fixed rate, and record latency from the *intended* send time. HdrHistogram's
  `recordValueWithExpectedInterval` corrects for this.
- **Don't store every sample on the hot path.** A `List<Long>` boxes every value, grows without
  limit, and sorting it for each report is O(n log n). Use a **histogram**.

### Log-linear histograms (the HdrHistogram idea)

Group values by their highest set bit (powers of two), then split each group into
2<sup>k</sup> linear sub-buckets. With k = 7, every bucket is narrower than 1/128 of its
values, which gives under 1% relative error at any magnitude, from nanoseconds to hours, in
a fixed `long[64 × 128]` array of 64 KB:

```
index(value) = value < 128 ? value
             : (highestBit - 7 + 1) * 128 + ((value >>> (highestBit - 7)) & 127)
```

`record` becomes one array increment, with no allocation and fixed memory. Percentiles walk
the cumulative counts to the target rank. In production, use
[HdrHistogram](https://github.com/HdrHistogram/HdrHistogram), which adds concurrency,
merging, serialisation and coordinated omission correction.

## JDK Flight Recorder

JFR is built in and cheap enough to leave on in production:

```sh
java -XX:StartFlightRecording=duration=60s,filename=rec.jfr,settings=profile ...
jfr print --events jdk.GarbageCollection,jdk.VirtualThreadPinned rec.jfr
```

Useful events include `jdk.GarbageCollection`, `jdk.ObjectAllocationSample`,
`jdk.VirtualThreadPinned`, `jdk.ExecutionSample` and `jdk.JavaMonitorEnter`. Open the
recording in JDK Mission Control. Recent JDKs have added more profiling events, such as
CPU-time sampling on Linux, which is experimental in Java 25. Check `jfr summary` on your JDK.

## Pitfalls

1. **Benchmarking in your IDE**, or with a debugger or agent attached.
2. **Too few forks.** JIT decisions vary between runs, so use 3 or more for real comparisons.
3. **Comparing across machines or JDKs** without saying so.
4. **Optimising what doesn't matter.** Profile the real system first (JFR, async-profiler),
   then benchmark the hot spot.
5. **Percentiles of averages.** Averaging p99s across hosts is meaningless. Merge histograms instead.

## The exercise: E13

**Goal:** replace `LatencyRecorder`'s sorted list with a fixed-size log-linear histogram.

**What the failing tests check:**

| Test | Why it fails today |
|------|--------------------|
| `p100IsTheMaximum` | The index `(int) (p / 100 * n)` equals `n` for p100: `IndexOutOfBoundsException`. |
| `recordDoesNotAllocate` | Every sample is boxed into a `List<Long>`. |
| `memoryDoesNotGrowWithTheNumberOfSamples` | The list grows forever. |
| `percentilesUseTheNearestRankAndAreAccurateToOnePercent` | Already passes. Keep it passing with the histogram. |

**Steps:**

1. Run `./mvnw -pl app test -Pexercises -Dgroups=e13`.
2. Replace the list with `long[] counts`, plus `count` and `max` fields.
3. Write `indexOf(value)` and `highestValueIn(index)`, and unit test them on their own:
   boundaries at 127, 128, 255, 256 and `Long.MAX_VALUE`.
4. Implement `percentile` with nearest rank over the cumulative counts. Return the bucket's
   highest value, capped at `max`.
5. `./mvnw verify`, remove the tags, open a PR.

**Stretch:** make it safe for one writer thread and one reader thread (the dashboard)
without locks. What would you use?
