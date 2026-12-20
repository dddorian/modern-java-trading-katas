# 03 · Record patterns and unnamed variables

**Final in:** record patterns Java 21 ([JEP 440](https://openjdk.org/jeps/440)); unnamed
variables and patterns Java 22 ([JEP 456](https://openjdk.org/jeps/456)) ·
**Exercise:** `E03RecordPatternsTest` (do E01 and E02 first)
**Examples:** [`examples/.../patterns`](../examples/src/main/java/com/modernjava/examples/patterns) and
[`PatternsExamplesTest`](../examples/src/test/java/com/modernjava/examples/patterns/PatternsExamplesTest.java)

## Why it matters

A type pattern (`case TradeExecuted t`) tells you *which* case you have. A **record
pattern** also takes the record apart and binds its components, at any depth, in the same
step. Code that walks nested data, such as an event that holds a trade or a swap that holds
two legs, shrinks to one line per case. The compiler checks every name and type, so a
copy-and-paste cast mistake can't happen.

```java
// type pattern + accessors
case TradeExecuted t -> t.trade().priceTicks() * t.trade().quantity();

// nested record pattern
case TradeExecuted(_, Trade(_, _, _, _, long price, long qty)) -> price * qty;
```

## Syntax

A record pattern is the record's name followed by a pattern for each component, **in
declaration order**:

```java
record Leg(String currency, long notional, String valueDate) { }
record Swap(Leg near, Leg far) implements FxProduct { }

case Swap(Leg(var nearCcy, var near, _), Leg(var farCcy, var far, _)) -> ...
```

Each component pattern can be:

| Component pattern | Meaning |
|-------------------|---------|
| `long price` | A type pattern: binds the component. The type must be compatible with the component type. |
| `var price` | Infers the component's type. |
| `Leg(...)` | A nested record pattern. |
| `_` | The **unnamed pattern** (Java 22): matches anything and binds nothing. |

Record patterns work in `switch` and in `instanceof`:

```java
return product instanceof Swap(Leg(_, long near, _), Leg(_, long far, _)) && near == -far;
```

The full example:

```java
public long netExposure(FxProduct product, String currency) {
    return switch (product) {
        case Spot(Leg(var ccy, var notional, _)) when ccy.equals(currency) -> notional;
        case Forward(Leg(var ccy, var notional, _), _) when ccy.equals(currency) -> notional;
        case Swap(Leg(var nearCcy, var near, _), Leg(var farCcy, var far, _)) ->
                (nearCcy.equals(currency) ? near : 0) + (farCcy.equals(currency) ? far : 0);
        case Spot _, Forward _ -> 0;     // several patterns in one case, none binding
    };
}
```

## Unnamed variables and patterns (Java 22)

`_` says "I don't need this", and both the reader and the compiler know it is unused:

- In patterns: `case OrderAccepted _ ->` and `Trade(_, _, _, _, long price, long qty)`
- In declarations you must write but never read:
  `catch (NumberFormatException _)`, `for (var _ : list)`, `(a, _) -> a` in lambdas,
  `try (var _ = lock.acquire())`.
- **Several patterns in one case** are allowed only when none of them binds a variable:
  `case Spot _, Forward _ -> 0`. `case OrderCancelled(_, long q), OrderExpired(_, long q)`
  is **not** allowed, so write two cases.

## Rules and details

- **Exhaustiveness still applies.** Nested patterns are checked too: the switch above is
  exhaustive because the unguarded `Swap(...)` case and the final `Spot _, Forward _` case
  cover every product.
- **Guards** (`when`) can use any bound variable.
- **Generic records:** type arguments are inferred. `case Box(String s)` works on a `Box<?>`.
  See [`Box`](../examples/src/main/java/com/modernjava/examples/patterns/Box.java).
- **Null components:** a nested record pattern never matches a `null` component. Neither
  does a type pattern on a component, unless that type pattern is "total" for the component
  type, as `var x`, `Object x` and `_` are. `Spot(Leg(_, _, _))` does not match `new Spot(null)`,
  but `Spot(var leg)` does.
- Patterns call the record's **accessor methods**. If you override an accessor, the pattern
  sees your version.
- Only records can be deconstructed. Ordinary classes can't, yet ("deconstruction patterns"
  for classes are a future feature).

## Primitive types in patterns (preview in Java 25)

[JEP 507](https://openjdk.org/jeps/507), a third preview in Java 25, lets patterns and
`switch` work with primitives, for example `case int i when i > 100` on an `int`, or matching
a `long` component as `int` only when it fits. It is preview only, so the exercises don't
need it. Know that it is coming.

## Pitfalls

1. **Positional fragility.** Record patterns depend on component *order*. Reordering or
   inserting a component in a record breaks every pattern that names it. That is usually a
   helpful compile error, but it can be surprising for widely used records.
2. **Over-deep patterns** are hard to read. Two levels is usually the limit, so bind the
   inner record and use its accessors instead.
3. **Primitive widening:** a component pattern's type must be compatible. `long price` on a
   `long` component is fine, `int price` isn't (until primitive patterns become final).

## The exercise: E03

**Goal:** rewrite `ActivitySummariser` with an exhaustive switch and record patterns, which
removes a runtime bug.

**The bug:** someone copied the `OrderCancelled` branch to handle `OrderExpired`, and kept
the cast:

```java
} else if (event instanceof OrderExpired) {
    OrderCancelled expired = (OrderCancelled) event;   // ClassCastException
```

**What the failing tests check:**

| Test | Why it fails today |
|------|--------------------|
| `countsCancelledAndExpiredQuantityAsRemoved` | The `ClassCastException` above. |
| `activitySummaryIsARecord` | It is still a hand-written class. |

**Steps:**

1. Make `ActivitySummary` a record.
2. Replace the `if` chain with a `switch` over `OrderEvent`: no default, record patterns for
   `TradeExecuted`, `OrderCancelled` and `OrderExpired`, and `_` where you don't need a value.
3. Run `./mvnw -pl app test -Pexercises -Dgroups=e03`, then `./mvnw verify`, remove the
   tags and open a PR.

**Stretch:** total up with a stream and `reduce` instead of mutable counters. Is that
clearer here? On a hot path, would you accept one allocation per event? (The reference
solution makes a different choice than you might.)
