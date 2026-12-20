# 08 · Scoped values

**Final in:** Java 25 ([JEP 506](https://openjdk.org/jeps/506)), after four previews from
Java 21 · **Exercise:** `E08ScopedValuesTest` (do E06 and E07 first)
**Examples:** [`CurrentUser`](../examples/src/main/java/com/modernjava/examples/scoped/CurrentUser.java) and
[`ScopedValuesExamplesTest`](../examples/src/test/java/com/modernjava/examples/scoped/ScopedValuesExamplesTest.java)

## Why it matters

Request context, such as the trader id, correlation id, entitlements or a transaction, needs
to reach code deep in the call stack without being passed through every method. Since Java
1.2 the tool for that has been `ThreadLocal`, which has three problems:

1. **Unbounded lifetime.** A value stays until someone calls `remove()`. Forget it on one
   path, such as an exception in `TradingDesk.requestQuote`, and the next request on that
   pooled thread runs **as the previous trader**. That is a security bug, and it is the bug
   in exercise 8.
2. **Unconstrained mutation.** Any code can call `set()` at any time, so you can't reason
   about where a value came from.
3. **Expensive or absent inheritance.** Values don't follow work to other threads unless you
   copy them by hand, as the aggregator does today. `InheritableThreadLocal` copies the whole
   map into every child thread, which is a poor fit for millions of virtual threads.

A **scoped value** is bound for the **dynamic extent** of one method call. It is readable
by anything that call invokes, immutable while bound, and **automatically unbound** when the
call returns or throws. It is also inherited, cheaply, by subtasks forked in a
`StructuredTaskScope`.

## The API

```java
static final ScopedValue<RequestContext> CURRENT = ScopedValue.newInstance();

// bind for the duration of a call
ScopedValue.where(CURRENT, context).run(() -> handle());           // Runnable
T result = ScopedValue.where(CURRENT, context).call(() -> work()); // CallableOp<T, X>: may throw X

// several bindings at once
ScopedValue.where(USER, "alice").where(DESK, "rates").run(...);

// read
CURRENT.get();          // throws NoSuchElementException if unbound
CURRENT.isBound();
CURRENT.orElse(fallback);
CURRENT.orElseThrow(() -> new IllegalStateException("no context"));
```

- **Rebinding:** an inner `where(CURRENT, other).run(...)` shadows the outer value for the
  inner call only, and the outer value is back afterwards. Code can't *change* the value it
  was given. It can only run a narrower call with a different value.
- **Inheritance:** subtasks forked in a `StructuredTaskScope` see the bindings that were in
  effect when the scope was opened. This works because the scope guarantees the subtasks
  finish before the binding ends. **Plain executor threads do not inherit**, and the
  `plainExecutorThreadsDoNotInheritTheBinding` example test proves it.
- **Cost:** reading a scoped value is designed to be as fast as reading a local variable once
  the JIT has optimised it, and binding allocates very little. There is no per-thread map to copy.

## ThreadLocal versus ScopedValue

| | `ThreadLocal` | `ScopedValue` |
|-|---------------|---------------|
| Lifetime | Until `remove()`, which is easy to leak | Exactly one call, and can't leak |
| Mutability | `set()` anywhere | Immutable while bound. Rebind for a nested call. |
| Child threads | Copy by hand, or `InheritableThreadLocal` copies the map | Inherited by `StructuredTaskScope` forks at no cost |
| Good for | Per-thread mutable caches on platform threads | Context passed down a call tree |

`ThreadLocal` is not deprecated. Keep it for genuinely per-thread mutable state, such as a
reusable buffer on a pinned platform thread in a hot loop. That's a common low-latency
pattern, and it is the opposite of the request-context use case.

## Checked exceptions

`call` takes a `ScopedValue.CallableOp<T, X extends Throwable>`, which has **one**
exception type parameter. A lambda that throws two checked exceptions, such as
`NoQuotesException` and `InterruptedException`, makes javac infer `X` as `Exception`. Either
catch and rethrow the precise types at the boundary (the reference `TradingDesk` does this),
or keep the context code in one place, such as a `callAs` helper, so the widening happens once.

## Pitfalls

1. **Binding outside the scope you fork in.** Bind first, *then* open the
   `StructuredTaskScope` inside the bound call. Subtasks see the bindings in effect when the
   scope was opened.
2. **Expecting inheritance into `ExecutorService` threads.** It doesn't happen. Pass the
   value explicitly, or use a scope.
3. **Storing mutable objects in a scoped value.** The binding is immutable, but the object
   might not be. Prefer records.
4. **Reading `get()` where the value may be unbound**, for example in a library also called
   from batch jobs. Use `orElse` or `isBound`.

## The exercise: E08

**Goal:** replace the `ThreadLocal` in `RequestContext` with a `ScopedValue`, which fixes a
context leak and deletes the hand-copying code.

**What the failing tests check:**

| Test | Why it fails today |
|------|--------------------|
| `noContextIsLeftBehindAfterAFailedRequest` | `TradingDesk.requestQuote` clears the context only on the success path. |
| `requestContextIsCarriedByAScopedValueNotAThreadLocal` | It uses a `ThreadLocal`. |
| `concurrentRequestsEachSeeTheirOwnContext` | Already passes. Keep it passing. |

**Steps:**

1. Run `./mvnw -pl app test -Pexercises -Dgroups=e08`.
2. In `RequestContext`: swap the `ThreadLocal` for `ScopedValue<RequestContext>`, rewrite
   `callAs` with `ScopedValue.where(...).call(...)`, implement `current()` and `isSet()`, and
   **delete `set` and `clear`**. Then let the compiler show you every place that used them.
3. `TradingDesk.requestQuote` becomes a `callAs` call.
4. In `QuoteAggregator`, delete the code that copies the context into each subtask. Forks
   inherit it now. (This relies on exercise 7: why?)
5. Update `QuoteAggregatorTest`, which uses `set` and `clear`, to bind the context with `callAs`.
6. `./mvnw verify`, remove the tags, open a PR.
