# Theory notes

Read each note, and run and read its examples, **before** starting the exercise. Every
code sample in a note lives in the `examples` module with JUnit tests, so you can change
it and see what happens:

```sh
./mvnw -pl examples test
```

## Before you start

[JUnit 6 for JUnit 5 users](00-junit-6.md): what changed, what was added since 5.10, and
every JUnit and AssertJ feature the tests in this project use.

## Step 2: data modelling

| # | Note | Exercise test | What you fix |
|---|------|---------------|--------------|
| 1 | [Records](01-records.md) | `E01RecordsTest` | Hand-written value classes and their `equals` bugs |
| 2 | [Sealed types and pattern matching for switch](02-sealed-types-and-switch.md) | `E02SealedEventsTest` | An event type nobody handled |
| 3 | [Record patterns and unnamed variables](03-record-patterns.md) | `E03RecordPatternsTest` | A copy-and-paste cast bug |
| 4 | [Sequenced collections](04-sequenced-collections.md) | `E04SequencedCollectionsTest` | A wrong-end eviction bug |
| 5 | [Text blocks](05-text-blocks.md) | `E05TextBlocksTest` | A missing email template |

## Step 3: concurrency

| # | Note | Exercise test | What you fix |
|---|------|---------------|--------------|
| 6 | [Virtual threads](06-virtual-threads.md) (and pinning) | `E06VirtualThreadsTest` | Pool starvation in the quote aggregator |
| 7 | [Structured concurrency](07-structured-concurrency.md) (preview) | `E07StructuredConcurrencyTest` | Losing venue calls that keep running, and "first" meaning first failure |
| 8 | [Scoped values](08-scoped-values.md) | `E08ScopedValuesTest` | A trader's context leaking into the next request |

## Generics

| # | Note | Exercise test | What you fix |
|---|------|---------------|--------------|
| 9 | [Generics fundamentals](09-generics-fundamentals.md) | `E09GenericTypesTest` | A raw-typed cache and an `Integer`/`Long` `ClassCastException` |
| 10 | [Wildcards, variance and type tokens](10-wildcards-and-type-tokens.md) | `E10TypeTokensAndWildcardsTest` | An event bus that misses subtypes and rejects valid listeners |
| 11 | [Generics with records, sealed types and patterns](11-generics-records-and-patterns.md) | `E11GenericSealedTypesTest` | A Quote-only `Outcome` whose `map` ignores failures |

## Step 4: performance

| # | Note | Exercise test | What you fix |
|---|------|---------------|--------------|
| 12 | [Measuring performance: JMH, latency and percentiles](12-measuring-performance.md) | `E13LatencyHistogramTest` | A latency recorder that boxes, grows forever and crashes on p100 |
| 13 | [Memory, allocation and garbage collection](13-memory-and-gc.md) | `E12AllocationFreeTest` | A VWAP that allocates per trade, walks history and truncates |

The JMH benchmarks for step 4 are in [`benchmarks/`](../benchmarks/src/main/java/com/modernjava/benchmarks).
Build and run them with:

```sh
./mvnw -pl benchmarks package -DskipTests
java --enable-preview -jar benchmarks/target/benchmarks.jar -prof gc
```

## Order

Do the steps in order. Inside a step, each exercise builds on the one before. Exercise 11
assumes exercises 1, 2 and 9. Exercises 12 and 13 are independent of the rest.
