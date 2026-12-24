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
| `benchmarks/` | JMH benchmarks for the performance step. |
| `docs/` | One theory note per exercise. Read it before the exercise. |

```
app/src/main/java/com/modernjava/trading
├── domain       Order, Trade, Side
├── events       OrderEvent hierarchy, EventDescriber, ActivitySummariser
├── book         OrderBook (matching) and PriceLevel
├── quotes       QuoteAggregator, TradingDesk, venues, RequestContext, AuditTrail
├── tape         TradeTape
├── report       TradeReportFormatter
├── marketdata   LastValueCache, MarketDataHandler, EventBus, VwapCalculator
├── metrics      LatencyRecorder
└── common       Outcome
```

## Requirements

- JDK 25 (any distribution, e.g. Temurin 25)
- Nothing else: the Maven wrapper downloads Maven 3.9.16

The build compiles and tests with `--enable-preview`, because structured concurrency is
a preview API in Java 25. In your IDE, set the language level to "25 (Preview)".

## Build

```sh
./mvnw verify                 # everything
./mvnw -pl app test           # just the app
./mvnw -pl examples test      # just the note examples
```

On Windows use `mvnw.cmd`.

## How the exercises work

Exercise tests live in `app/src/test/java/com/modernjava/trading/exercises`. They are
tagged `exercise`, so the normal build (and CI) skips them until you have solved them.

Coming from JUnit 5? Read [JUnit 6 for JUnit 5 users](docs/00-junit-6.md) first.

1. Read the note for the exercise in [`docs/`](docs/README.md), and run its examples.
2. Create a branch, for example `git switch -c e01-records`.
3. Run the exercise and watch it fail:
   ```sh
   ./mvnw -pl app test -Pexercises -Dgroups=e01
   ```
4. Fix the app using the feature from the note. Don't weaken or delete any test.
   Changing call sites in the baseline tests is expected, for example `getOrderId()`
   becoming `orderId()`.
5. When it passes, delete the two `@Tag` lines from the exercise class so it joins the
   normal build, run `./mvnw verify`, and open a pull request for review.

Run every exercise at once with `./mvnw -pl app test -Pexercises -Dgroups=exercise`.

## Solutions

The `solutions` branch has one commit per exercise. Try first, then compare:

```sh
git fetch origin solutions
git diff main origin/solutions -- app/src/main   # everything
git log --oneline origin/solutions               # find the "Solution N" commit
git show <commit>                                # one solution on its own
```
