# 13 · Memory, allocation and garbage collection

**Covers:** allocation-free hot paths, generational ZGC (Java 21 [JEP 439](https://openjdk.org/jeps/439),
the default ZGC mode since Java 23 [JEP 474](https://openjdk.org/jeps/474)), compact object
headers (Java 25 [JEP 519](https://openjdk.org/jeps/519)), and AOT caching for warm-up
(Java 24–25 [JEP 483](https://openjdk.org/jeps/483), [JEP 514](https://openjdk.org/jeps/514),
[JEP 515](https://openjdk.org/jeps/515)) · **Exercise:** `E12AllocationFreeTest`
**Examples:** [`AllocationMeter`](../examples/src/main/java/com/modernjava/examples/performance/AllocationMeter.java) and
[`PerformanceExamplesTest`](../examples/src/test/java/com/modernjava/examples/performance/PerformanceExamplesTest.java)

## Why it matters

Allocation in Java is fast: a pointer bump in a thread-local allocation buffer (TLAB).
Collection is what costs you. Every allocated byte brings the next GC cycle closer, and
on a latency-sensitive path the pauses (or the concurrent GC threads competing for cores)
show up in your p99.9. Modern collectors have made pauses tiny, but **not allocating on
the hot path** is still the most reliable way to stay predictable, and it is a habit that
trading systems rely on.

## Where allocation hides

| Code | Allocates? |
|------|-----------|
| `long total += price * qty` | No |
| `List<Long>.add(1_000L)` | **Yes**: a `Long` (values outside −128..127 aren't cached), plus array growth |
| `map.merge(symbol, 1_000L, Long::sum)` | **Yes**: a boxed result, and possibly a node |
| `"VOD.L" + ":" + price` | **Yes**: a new String and its byte array |
| A lambda that captures variables | Often: a new instance per evaluation, unless the JIT removes it |
| `for (Long x : list)` | The iterator usually gets scalar-replaced by escape analysis. Unboxing doesn't allocate. |
| Varargs `log.debug("{} {}", a, b)` | **Yes**: an `Object[]`, plus boxing of primitives, even when debug is off |
| `Optional.of(x)` and `new Record(...)` | Yes, unless the object doesn't escape and the JIT scalar-replaces it |

**Escape analysis:** if C2 proves an object never leaves a compiled method, it can replace the
object with its fields in registers (scalar replacement). That is powerful but fragile. It
depends on inlining, method size and JIT tier, so don't *rely* on it for guarantees. Test.

## Measuring allocation

- **In unit tests:** `com.sun.management.ThreadMXBean.getCurrentThreadAllocatedBytes()` counts
  the bytes this thread has allocated. Wrap it as in `AllocationMeter` and assert a budget,
  such as "100,000 calls allocate under 1 KB". That gives a regression guard in CI.
- **In benchmarks:** JMH `-prof gc` reports `gc.alloc.rate.norm` in bytes per operation.
  `BoxingBenchmark` shows 48 B/op for a `HashMap` merge and 0 for a `long[]`.
- **In production:** the JFR `jdk.ObjectAllocationSample` event, or async-profiler's `alloc` mode.

## Designing allocation-free hot paths

1. **Keep running totals instead of history.** VWAP needs only `Σ price × qty` and `Σ qty`,
   two `long`s, and not every trade (exercise 12).
2. **Use primitives and primitive collections.** Use `long[]` indexed by instrument id, or
   Agrona and Eclipse Collections primitive maps. Avoid `Map<String, Long>` on the hot path.
3. **Pre-allocate and reuse.** Use ring buffers (LMAX Disruptor), object pools for large
   message objects, and reused `StringBuilder`s or direct `ByteBuffer`s for encoding.
4. **Guard against overflow.** `Math.multiplyExact` and `addExact` cost almost nothing and turn
   silent corruption into an exception.
5. **Single writer.** Keep mutable hot-path state owned by one thread. No locks also means no
   allocation from lock inflation.
6. **Records and modern features are fine on the hot path when they don't escape**, and
   `DispatchBenchmark` and `ObjectHeaderBenchmark` let you measure that. Off the hot path,
   take the readability.

## Garbage collectors in Java 25

| Collector | Flag | Character |
|-----------|------|-----------|
| **G1** | default | Balanced throughput and pause times. Region-based. Pause target `-XX:MaxGCPauseMillis` (200 ms default). |
| **ZGC** | `-XX:+UseZGC` | Concurrent, with **sub-millisecond pauses** regardless of heap size. Generational since Java 21, the only mode since Java 24 ([JEP 490](https://openjdk.org/jeps/490) removed non-generational). Uses more CPU and memory headroom. |
| **Shenandoah** | `-XX:+UseShenandoahGC` | Concurrent with low pauses. Generational mode became a product feature in Java 25 ([JEP 521](https://openjdk.org/jeps/521)). Availability depends on your JDK vendor. |
| **Parallel** | `-XX:+UseParallelGC` | Highest throughput, with long pauses. For batch jobs. |
| **Serial** | `-XX:+UseSerialGC` | Single-threaded. For small heaps and containers with one CPU. |

**For a latency-sensitive trading service**, generational ZGC is usually the first thing to
try. Then size the heap so the allocation rate leaves ZGC enough headroom: watch for
"allocation stalls" in GC logs (`-Xlog:gc*`). Even with sub-millisecond pauses, an
allocation-heavy hot path still pays in CPU and cache misses, so the habits above still matter.

Ergonomics: on a machine with fewer than 2 CPUs or under about 1.8 GB of memory (common in
containers), the JVM picks **Serial** by default. Always set the collector explicitly in production.

## Compact object headers (Java 25)

Every object starts with a header. On 64-bit HotSpot it was 12 bytes (an 8-byte mark word
plus a 4-byte compressed class pointer). With **`-XX:+UseCompactObjectHeaders`** (a product
flag in Java 25, opt-in) it is **8 bytes**. Objects are padded to 8 bytes, so the saving
depends on the fields:

| Object | Standard | Compact |
|--------|----------|---------|
| `record Price(long ticks)` | 12 + 8 = 20, padded to **24** | 8 + 8 = **16** |
| `record Tick(long id, long price)` | 12 + 16 = 28, padded to **32** | 8 + 16 = **24** |
| `Long` | 24 | 16 |
| `record Flag(boolean on)` | 12 + 1 = 13, padded to 16 | 8 + 1 = 9, padded to 16, so no saving |

`ObjectHeaderBenchmark` measured 56 B/op (standard) against 40 B/op (compact) for one `Price`
plus one `Tick`. Fewer bytes means more objects per cache line and less GC work. The JEP
reports about 22% less heap and 8% less CPU time on the SPECjbb2015 benchmark. Test it with your
workload before enabling it in production.

## Warm-up: AOT cache (Java 24–25)

Trading systems often warm up before the market opens, by replaying traffic so the JIT
compiles the hot paths. Project Leyden's **AOT cache** moves some of that work to a
training run:

```sh
java -XX:AOTCacheOutput=app.aot -jar app.jar     # training run (Java 25, JEP 514)
java -XX:AOTCache=app.aot -jar app.jar           # production: classes preloaded and linked, method profiles ready
```

Java 24 caches loaded and linked classes (JEP 483). Java 25 adds method profiles (JEP 515),
so the JIT reaches optimised code sooner. It doesn't replace warm-up for latency-critical
paths, but it shortens it. Measure time to first fast order with and without the cache.

## Pitfalls

1. **Trusting escape analysis** for a guarantee. Test allocation directly.
2. **Logging on the hot path** with varargs and boxing, even at a disabled level.
3. **"GC-free" designs that leak.** Unbounded pools or caches turn GC pressure into an OOM.
4. **Tuning flags you copied.** Measure every flag with JFR and GC logs on your workload.

## The exercise: E12

**Goal:** make `VwapCalculator` allocation-free and constant-time, and fix its rounding bug.

**What the failing tests check:**

| Test | Why it fails today |
|------|--------------------|
| `vwapKeepsItsFraction` | `notional / volume` is integer division, so 100.5 becomes 100. |
| `onTradeDoesNotAllocate` | Two boxed `Long`s per trade, plus list growth. |
| `readingTheVwapTakesConstantTimeWhateverTheHistory` | `vwap()` walks every trade ever seen. |

**Steps:**

1. Run `./mvnw -pl app test -Pexercises -Dgroups=e12`.
2. Replace the lists with two `long` running totals. Use `Math.multiplyExact` and
   `Math.addExact` to detect overflow.
3. Divide in floating point.
4. `./mvnw verify`, remove the tags, open a PR.
5. Then run `BoxingBenchmark` with `-prof gc`, and `ObjectHeaderBenchmark`, and compare what you
   see with the tables above.
