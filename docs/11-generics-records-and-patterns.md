# 11 · Generics with records, sealed types and patterns

**Builds on:** notes 01–03, 09 and 10 · **Exercise:** `E11GenericSealedTypesTest`
(do E01, E02 and E09 first)
**Examples:** [`Tree`](../examples/src/main/java/com/modernjava/examples/generics/Tree.java),
[`Pair`](../examples/src/main/java/com/modernjava/examples/generics/Pair.java) and
[`GenericsExamplesTest`](../examples/src/test/java/com/modernjava/examples/generics/GenericsExamplesTest.java)

## Why it matters

The data-oriented style from step 2 (records, sealed interfaces and pattern-matching
switches) becomes much more reusable once the types are generic. A single `Outcome<T>` serves
quotes, fills and cancels. A single `Tree<T>` or `Page<T>` serves every element type. The
compiler still checks exhaustiveness, and type arguments flow through patterns.

## Generic records

```java
public record Pair<A, B>(A first, B second) {
    public <C> Pair<A, C> mapSecond(Function<? super B, ? extends C> mapper) {
        return new Pair<>(first, mapper.apply(second));
    }
}
```

- Everything from note 01 applies: compact constructors, accessors, `equals` and `hashCode`.
- The generated `equals` compares components. Because of erasure, a `Pair<String, Long>` and
  a `Pair<String, Integer>` with equal-looking contents can't be told apart by type, only by
  the component values.
- Static factories (`Pair.of`) give better inference than the constructor in some contexts.

## Generic sealed types

```java
public sealed interface Outcome<T> permits Outcome.Success, Outcome.Failure {
    record Success<T>(T value) implements Outcome<T> { }
    record Failure<T>(String error) implements Outcome<T> { }

    static <T> Outcome<T> success(T value) { return new Success<>(value); }
    static <T> Outcome<T> failure(String error) { return new Failure<>(error); }

    default <U> Outcome<U> map(Function<? super T, ? extends U> mapper) {
        return switch (this) {
            case Success<T>(T value) -> success(mapper.apply(value));
            case Failure<T>(String error) -> failure(error);   // a new Failure<U>: same error, new type
        };
    }
}
```

**Rules:**

- Each permitted subtype declares its own type parameter and passes it up:
  `record Success<T>(T value) implements Outcome<T>`.
- A subtype may also *fix* the type argument, for example
  `record QuoteFailure(String error) implements Outcome<Quote>`. Exhaustiveness is then
  checked per type: a switch over `Outcome<Fill>` doesn't need the `QuoteFailure` case,
  because it can't occur.
- A `Failure<T>` carries no `T`, so you can't simply return `this` from `map` as an
  `Outcome<U>`. Create a new `Failure<U>`, or use an unchecked cast with a comment. The new
  instance is the clean choice.
- Methods with a body go in the interface as `default` methods. The behaviour lives in one
  switch, so adding a case shows you every operation that needs updating.

## Patterns with generic types

```java
case Success<T>(T value) -> ...     // explicit type arguments
case Node(var left, var right) -> ...   // inferred from the selector's type
case Leaf<?> _ -> ...               // a wildcard when you don't care
```

- **Inference:** in a record pattern you may leave out the type arguments (`case Node(var l, var r)`),
  and the compiler infers them from the type being switched on. That is less noisy, and the
  `depth` example uses it.
- **Unchecked patterns are rejected.** `obj instanceof Box<String> b` on an `Object` is a
  compile error, because erasure means it can't be checked. On a `Box<?>`, `case Box(String s)`
  works because it checks the *component* at runtime.
- **Exhaustiveness** works with generic sealed hierarchies exactly as in note 02.

## Design notes

- **`Outcome<T>` versus exceptions:** a value type for failures suits fan-out code, where you
  want to collect per-venue results and keep going. Exceptions remain the right choice for
  bugs and for failures nobody nearby can handle.
- Keep the API small: `map`, `orElse`, and perhaps `flatMap` and `fold`. Don't rebuild a
  functional programming library inside a trading system.
- On hot paths, remember that every `Success<T>` is an allocation and `T` is boxed for primitives.

## Pitfalls

1. **Forgetting `? super` and `? extends`** on function parameters (`map(Function<T, U>)`)
   makes callers fight the compiler. Apply PECS (note 10).
2. **Raw `Outcome`** in a signature turns off all of this checking. Use `Outcome<?>` if you
   don't care about the type.
3. **Putting `null` in a generic record** defeats `map` and `orElse`. Reject it in the
   compact constructor.

## The exercise: E11

**Goal:** replace the Quote-only, flag-based `Outcome` class with a generic sealed type.

**What the failing tests check:**

| Test | Why it fails today |
|------|--------------------|
| `mappingAFailureLeavesItUnchangedAndNeverCallsTheMapper` | `map` calls the mapper with `null` and returns a success. |
| `outcomeIsASealedTypeWithOneTypeParameter` | It's a final class that only works for `Quote`. |
| `successAndFailureAreRecords` | No subtypes. |
| `mapCanChangeTheValueType` | `map(Function<Quote, Quote>)` can't turn a quote into a price. |
| `successStillMapsAndFallsBack` | Already passes. Keep it passing. |

**Steps:**

1. Run `./mvnw -pl app test -Pexercises -Dgroups=e11`.
2. Write `sealed interface Outcome<T>` with records `Success<T>(T value)` and
   `Failure<T>(String error)`, keeping the `success` and `failure` factory methods.
3. Implement `map` and `orElse` as `default` methods with a pattern-matching switch, and
   delete `getValue()` and `getError()`. Callers can deconstruct instead.
4. Update `OutcomeTest` if needed, run `./mvnw verify`, remove the tags, open a PR.

**Stretch:** add `flatMap` and a `static <T> Outcome<List<T>> all(List<Outcome<T>>)`. What
should it do when several fail?
