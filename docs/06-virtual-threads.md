# 06 · Virtual threads

**Final in:** Java 21 ([JEP 444](https://openjdk.org/jeps/444)); synchronized without
pinning in Java 24 ([JEP 491](https://openjdk.org/jeps/491)) · **Exercise:** `E06VirtualThreadsTest`
**Examples:** [`examples/.../virtualthreads`](../examples/src/main/java/com/modernjava/examples/virtualthreads) and
[`VirtualThreadsExamplesTest`](../examples/src/test/java/com/modernjava/examples/virtualthreads/VirtualThreadsExamplesTest.java)

## Why it matters

A platform thread (`new Thread`, or a thread in a pool) is a thin wrapper around an OS thread.
It costs around 1 MB of reserved stack, kernel scheduling and a context switch, so you can
have thousands of them, not millions. To serve many concurrent *blocking* operations, such
as venue calls, database queries or REST requests, Java 11 gave you two choices:

1. **A bounded pool**, which **queues** the work. If the quote aggregator has 4 threads and
   1,000 venues that each take 100 ms, the last venue starts after 25 seconds. That is
   *pool starvation*, and it is the bug in exercise 6.
2. **Asynchronous code** (`CompletableFuture`, reactive streams), which scales but loses
   readable stack traces, `try`/`catch`/`finally`, debuggers that step naturally, and
   `ThreadLocal`-based context.

A **virtual thread** is a `java.lang.Thread` implemented by the JVM rather than the OS. It
costs a few hundred bytes to start, and its stack lives on the heap and grows as needed.
When it blocks on I/O, a lock or `sleep`, the JVM **unmounts** it from its *carrier*
(a platform thread in a `ForkJoinPool`) and runs another virtual thread on that carrier.
Blocking code becomes cheap, so you can write simple thread-per-task code again, at the
scale of asynchronous code.

## Creating virtual threads

```java
try (ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor()) {
    for (VenueClient venue : venues) {
        executor.submit(() -> venue.fetchQuote(symbol));   // one new virtual thread per task
    }
}   // close() waits for all tasks (ExecutorService is AutoCloseable since Java 19)

Thread.startVirtualThread(() -> work());
Thread t = Thread.ofVirtual().name("venue-", 1).start(() -> work());    // venue-1, venue-2, ...
ThreadFactory factory = Thread.ofVirtual().name("md-", 0).factory();
thread.isVirtual();
```

## Rules of thumb

- **Don't pool virtual threads.** They are cheap and disposable: create one per task. A
  "virtual thread pool" brings back the queueing you were trying to remove.
- **Limit concurrency with a `Semaphore`, not a pool size.** If a venue allows 5 open
  requests, write that rule down. See
  [`LimitedVenue`](../examples/src/main/java/com/modernjava/examples/virtualthreads/LimitedVenue.java).
- **They help with waiting, not with CPU-bound work.** 10,000 virtual threads that compute
  still share `availableProcessors()` carriers. Virtual threads raise *throughput* for I/O
  work, and don't make any one task faster.
- **They are always daemon threads**, and their priority is fixed.
- **`ThreadLocal` works, but don't use it as a cache.** A `ThreadLocal<StringBuilder>` that
  saves an allocation per pool thread allocates once per *task* with virtual threads. The
  `threadLocalCachesAreRebuiltForEveryVirtualThread` example test shows 1,000 buffers for
  1,000 tasks. For request context, use scoped values instead (note 08).

## Pinning

A virtual thread is **pinned** when it can't unmount while blocked, so it holds its carrier
for the whole wait. With only a few carriers, a few pinned threads can stall everything.

| Cause | Java 21–23 | Java 24+ |
|-------|-----------|----------|
| Blocking inside `synchronized` (including `Object.wait()`) | **Pins** | Fixed by JEP 491: unmounts normally |
| Blocking inside a native method or a foreign function | Pins | Still pins |
| Blocking in a class initializer (`static {}`) | Pins | Still pins |

The `synchronizedNoLongerPinsSinceJava24` example runs 200 virtual threads that each sleep
50 ms inside `synchronized`. On Java 21 that takes about 2.5 s on 4 cores. On Java 25 it
takes about 50 ms.

**If you are still on Java 21** (common in banks): replace `synchronized` around blocking
calls with `ReentrantLock`, which never pinned. Detect pinning with the JFR event
`jdk.VirtualThreadPinned`, which is enabled by default with a 20 ms threshold. The old
`-Djdk.tracePinnedThreads` flag was removed in Java 24.

## How scheduling works

- The scheduler is a FIFO `ForkJoinPool` of carriers, with parallelism equal to
  `availableProcessors()` by default. You can tune it with `-Djdk.virtualThreadScheduler.parallelism`
  and `-Djdk.virtualThreadScheduler.maxPoolSize`.
- Scheduling is **not preemptive by time slice**. A virtual thread gives up its carrier only
  when it blocks, so a tight CPU loop keeps its carrier until it finishes.
- Thread dumps: `jcmd <pid> Thread.dump_to_file -format=json file.json` includes virtual threads.

## Where they fit in a trading system

| Use virtual threads | Keep platform threads |
|---------------------|-----------------------|
| Fanning out to venues, pricing and reference data services | Matching engine and other single-threaded hot loops |
| FIX or REST gateways with many mostly idle sessions | Busy-spinning market data handlers, threads pinned to cores (affinity) |
| Database and blocking client libraries | Anything where a scheduling hiccup in the 10 µs range matters |

Virtual threads optimise throughput and code simplicity for work that waits. They don't
offer the tail-latency guarantees of a dedicated, core-pinned platform thread, so keep
those on the hot path.

## Pitfalls

1. **Unbounded fan-out against a fragile dependency.** You can now open 10,000 connections
   at once, and so can your bug. Add semaphores and timeouts.
2. **Expensive objects in `ThreadLocal`s**, as described above.
3. **`synchronized` on Java 21–23**: see pinning.
4. **Assuming a task runs on a particular carrier.** A virtual thread can move to a
   different carrier every time it unmounts.

## The exercise: E06

**Goal:** fix pool starvation in `QuoteAggregator.create`, which uses one platform thread per CPU core.

**What the failing tests check:**

| Test | Why it fails today |
|------|--------------------|
| `aThousandSlowVenuesAllAnswerWithinTheTimeout` | With 1,000 venues × 100 ms on N cores, most calls are still queued when the 1 s timeout hits. |
| `venueCallsRunOnVirtualThreads` | They run on pool threads. |

**Steps:**

1. Run `./mvnw -pl app test -Pexercises -Dgroups=e06`.
2. Change `QuoteAggregator.create`. It is a one-line fix, but read the javadoc you are replacing and update it.
3. Ask yourself whether `RequestContext` is still copied correctly onto each venue thread.
   (It is. Exercise 8 removes the need for copying altogether.)
4. `./mvnw verify`, remove the tags, open a PR.
