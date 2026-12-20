# 07 · Structured concurrency

**Status:** **preview** in Java 25 ([JEP 505](https://openjdk.org/jeps/505), fifth preview).
You must compile and run with `--enable-preview`, which this build already does. The API
was reworked in Java 25 (`StructuredTaskScope.open` and `Joiner`), and it may still change
in later releases. · **Exercise:** `E07StructuredConcurrencyTest` (do E06 first)
**Examples:** [`examples/.../structured`](../examples/src/main/java/com/modernjava/examples/structured) and
[`StructuredExamplesTest`](../examples/src/test/java/com/modernjava/examples/structured/StructuredExamplesTest.java)

## Why it matters

With an `ExecutorService`, a task you submit has no relationship to the code that submitted
it. Nothing stops that task from outliving its caller. That causes three classic bugs, and
the app has all of them:

1. **Leaked work.** `firmQuote` takes the first venue to answer and calls
   `CompletableFuture.cancel(true)` on the rest. **`CompletableFuture.cancel` does not
   interrupt the running task**, so the losing venue calls keep running, holding firm quotes
   you'll never use.
2. **Wrong failure semantics.** `CompletableFuture.anyOf` completes with the first future
   to *complete*, including one that failed. One broken venue that fails fast makes
   `firmQuote` fail, even though a healthy venue would have answered 50 ms later.
3. **Lost context and unreadable thread dumps.** Pool threads don't know which request they
   are working for.

**Structured concurrency** treats a group of concurrent subtasks as one unit of work with a
lexical scope, the same way a `{ }` block scopes local variables:

> Subtasks are forked inside a scope, and the scope does not close until every subtask has
> finished. When the code leaves the scope, by returning, throwing, timing out or being
> interrupted, all its subtasks are done.

## The API (Java 25)

```java
try (var scope = StructuredTaskScope.open(joiner, cf -> cf.withTimeout(timeout))) {
    Subtask<Long> price = scope.fork(() -> prices.price(symbol));   // starts a virtual thread
    Subtask<Long> limit = scope.fork(() -> credit.headroom(client));
    scope.join();                     // waits according to the joiner's policy
    return new Result(price.get(), limit.get());
}                                     // close(): cancels any stragglers and waits for them
```

| Piece | What it does |
|-------|--------------|
| `StructuredTaskScope.open()` | A scope that waits for all subtasks and fails if any fails. |
| `open(joiner)` and `open(joiner, config)` | A scope with a completion policy, plus optional configuration: `withTimeout`, `withName`, `withThreadFactory`. |
| `fork(Callable)` | Starts a subtask in a new **virtual thread** by default, and returns a `Subtask`. |
| `join()` | Waits, then returns the joiner's result. Throws `FailedException` (an unchecked wrapper around the subtask's exception) or `TimeoutException`. Both are nested in `StructuredTaskScope`. |
| `Subtask.state()` | `SUCCESS`, `FAILED` or `UNAVAILABLE` (not finished, or cancelled). |
| `Subtask.get()` and `exception()` | Valid only after `join()`, and only for the matching state. |
| `close()` | Cancels the scope if needed, interrupts unfinished subtasks, and **waits for them to finish**. |

### Built-in joiners

| Joiner | `join()` returns | Behaviour |
|--------|------------------|-----------|
| `awaitAllSuccessfulOrThrow()` | `null` | Waits for all. The first failure cancels the rest and is thrown. **The default for `open()`.** |
| `allSuccessfulOrThrow()` | `Stream<Subtask<T>>` | Same as above, but hands back the subtasks. |
| `anySuccessfulResultOrThrow()` | `T` | The first **success** wins and the others are cancelled. Throws only if *all* fail. |
| `awaitAll()` | `null` | Waits for all, whatever the outcome, and never cancels early. Inspect each `Subtask.state()` afterwards. |
| `allUntil(predicate)` | `Stream<Subtask<T>>` | Waits until the predicate holds for a completed subtask, then cancels the rest. |

### Custom joiners

Implement `Joiner<T, R>`: `onComplete(subtask)` is called as each subtask finishes, in that
subtask's thread, so it must be thread-safe. Returning `true` cancels the scope, and
`result()` builds what `join()` returns. See
[`Hedged.FirstN`](../examples/src/main/java/com/modernjava/examples/structured/Hedged.java),
which stops after the first N successes. Use a new joiner instance for every scope.

## Rules

- **Only the owner thread** (the one that opened the scope) may call `fork`, `join` and `close`.
- **Always use try-with-resources.** Calling `join()` before leaving the block is mandatory.
- **Cancellation means interruption.** Subtasks must respond to interrupts, so don't swallow
  `InterruptedException`. A subtask that is cancelled before it starts may never run at all.
- **Timeouts:** after `withTimeout`, `join()` throws `TimeoutException` and the scope is
  cancelled. Subtasks that had already succeeded still report `SUCCESS`, so you can use
  partial results. The reference solution for `aggregate` does exactly that with `awaitAll()`.
- **Scopes nest**, and they form a tree that thread dumps show (`jcmd <pid> Thread.dump_to_file -format=json`).
- **Scoped values are inherited** by forked subtasks (note 08). `ThreadLocal`s are not.

## Before and after

```java
// Java 11: firmQuote (two bugs)
Object first = CompletableFuture.anyOf(futures).get(timeout, MILLISECONDS);  // first to COMPLETE, even if it failed
futures.forEach(f -> f.cancel(true));                                       // does not interrupt anything

// Java 25
try (var scope = StructuredTaskScope.open(Joiner.<Quote>anySuccessfulResultOrThrow(),
                                          cf -> cf.withTimeout(timeout))) {
    venues.forEach(v -> scope.fork(() -> v.fetchQuote(symbol)));
    return scope.join();   // first SUCCESS; losers are interrupted and finished before close() returns
} catch (StructuredTaskScope.FailedException e) { ... } catch (StructuredTaskScope.TimeoutException e) { ... }
```

## Pitfalls

1. **Preview API:** classes compiled with `--enable-preview` run only on that exact Java
   version. Don't ship preview features to production without a plan for upgrades.
2. **`FailedException` and `TimeoutException` are unchecked.** Remember to catch them where
   you need to translate errors into domain errors (`NoQuotesException` here).
3. **Calling `Subtask.get()` on a failed or unfinished subtask** throws `IllegalStateException`.
   Check `state()` when you use `awaitAll()`.
4. **Swallowing interrupts** in a subtask makes `close()` wait for it anyway, so cancellation
   just becomes slow instead of instant.

## The exercise: E07

**Goal:** rewrite `firmQuote`, and then `aggregate`, with `StructuredTaskScope`.

**What the failing tests check:**

| Test | Why it fails today |
|------|--------------------|
| `theFirstSuccessfulVenueWinsEvenIfAnotherFailsSooner` | `anyOf` takes the first *completion*, which was a failure. |
| `losingVenueCallsAreInterruptedOnceThereIsAWinner` | `CompletableFuture.cancel(true)` doesn't interrupt. |
| `timesOutAndInterruptsVenuesThatNeverAnswer` | Same. The hanging call keeps running after the timeout. |
| `failsWithNoQuotesWhenEveryVenueFails` | Already passes. Keep it passing. |

**Steps:**

1. Run `./mvnw -pl app test -Pexercises -Dgroups=e07`.
2. Rewrite `firmQuote` with `Joiner.anySuccessfulResultOrThrow()` and `withTimeout`. Map
   `FailedException` and `TimeoutException` to `NoQuotesException`.
3. Rewrite `aggregate` with `Joiner.awaitAll()` and `withTimeout`. After a timeout, use
   the subtasks whose state is `SUCCESS`, and audit `UNAVAILABLE` ones as `TIMEOUT`.
4. The executor is no longer needed. Remove it, and update `QuoteAggregatorTest`, which builds
   the aggregator with one.
5. Keep copying `RequestContext` into each subtask for now. Exercise 8 makes that unnecessary.
6. `./mvnw verify`, remove the tags, open a PR.
