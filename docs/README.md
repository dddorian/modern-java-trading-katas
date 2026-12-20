# Theory notes

Read each note, and run and read its examples, **before** starting the exercise. Every
code sample in a note lives in the `examples` module with JUnit tests, so you can change
it and see what happens:

```sh
./mvnw -pl examples test
```

## Step 2: data modelling

| # | Note | Exercise test | What you fix |
|---|------|---------------|--------------|
| 1 | [Records](01-records.md) | `E01RecordsTest` | Hand-written value classes and their `equals` bugs |
| 2 | [Sealed types and pattern matching for switch](02-sealed-types-and-switch.md) | `E02SealedEventsTest` | An event type nobody handled |
| 3 | [Record patterns and unnamed variables](03-record-patterns.md) | `E03RecordPatternsTest` | A copy-and-paste cast bug |
| 4 | [Sequenced collections](04-sequenced-collections.md) | `E04SequencedCollectionsTest` | A wrong-end eviction bug |
| 5 | [Text blocks](05-text-blocks.md) | `E05TextBlocksTest` | A missing email template |

Do them in order: each builds on the one before.

## Coming next

| Step | Topic |
|------|-------|
| 3 | Concurrency: virtual threads, structured concurrency, scoped values, pinning |
| 4 | Performance: JMH, virtual vs platform threads, allocation, generational ZGC, compact object headers |
