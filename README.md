# Modern Java trading katas

Learn the Java 12 to 25 features that matter most by modernising a small trading
app, one failing test at a time.

The app is a price-time priority **order book** and a **quote aggregator** that
fans out to several venues. It starts out written the way you would have written
it in Java 11: hand-written POJOs, `instanceof` chains, a fixed thread pool,
`invokeAll` with timeouts, a `ThreadLocal` request context and JSON built with
string concatenation. Each exercise asks you to replace one of those with a
modern feature, guided by failing tests.

## Layout

| Path | What it is |
|------|------------|
| `app/` | The trading app and its tests. Exercises live here. |
| `examples/` | Runnable examples, with tests, for the theory notes. |
| `docs/` | One theory note per exercise. Read it before the exercise. |

```
app/src/main/java/com/modernjava/trading
├── domain   Order, Trade, Side
├── events   OrderEvent hierarchy and EventDescriber
├── book     OrderBook (matching) and PriceLevel
├── quotes   QuoteAggregator, venues, RequestContext, AuditTrail
└── report   TradeReportFormatter
```

## Requirements

- JDK 25 (any distribution, e.g. Temurin 25)
- Nothing else: the Maven wrapper downloads Maven 3.9.16

## Build

```sh
./mvnw verify                 # everything
./mvnw -pl app test           # just the app
./mvnw -pl examples test      # just the note examples
```

On Windows use `mvnw.cmd`.

## How the exercises work

1. Read the note in `docs/` for the exercise.
2. Run its examples and read their tests.
3. Check out the exercise branch, run `./mvnw -pl app test` and watch it fail.
4. Fix it using the feature from the note, without weakening any test.
5. Open a pull request for review.

Reference solutions live on a separate branch, so try first.
