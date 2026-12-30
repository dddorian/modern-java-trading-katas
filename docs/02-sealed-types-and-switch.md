# 02 · Sealed types and pattern matching for switch

**Final in:** sealed classes Java 17 ([JEP 409](https://openjdk.org/jeps/409)); switch
expressions Java 14 ([JEP 361](https://openjdk.org/jeps/361)); pattern matching for
`instanceof` Java 16 ([JEP 394](https://openjdk.org/jeps/394)); pattern matching for switch
Java 21 ([JEP 441](https://openjdk.org/jeps/441)) · **Exercise:** `E02SealedEventsTest`
**Examples:** [`examples/.../sealed`](../examples/src/main/java/com/modernjava/examples/sealed) and
[`SealedExamplesTest`](../examples/src/test/java/com/modernjava/examples/sealed/SealedExamplesTest.java)

## Why it matters

Trading systems are full of closed sets of cases: order events, execution reports,
instrument types and payment methods. Java 11 gave you two bad options:

- an **abstract class with subclasses**, handled with `instanceof` chains and casts. A
  missing branch compiles and fails at runtime with "Unknown event type".
- an **enum**, which is exhaustive but can't carry different data for each case.

Sealed types give you both: each case is its own type with its own data (usually a
record), and the compiler knows the complete list. Combined with a pattern-matching
`switch` and **no `default`**, adding a new case becomes a **compile error** wherever it
isn't handled. You find the gap at build time instead of in production.

## Sealed types

```java
public sealed interface Payment permits Payment.Wire, Payment.Sepa, Payment.Internal {

    long amountMinor();

    record Wire(long amountMinor, String swiftCode, boolean urgent) implements Payment { }
    record Sepa(long amountMinor, String iban) implements Payment { }
    record Internal(long amountMinor, String fromAccount, String toAccount) implements Payment { }
}
```

**Rules:**

- `permits` lists every direct subtype. You can leave it out if all the subtypes are in
  the same source file, and the compiler then infers it.
- Permitted subtypes must be in the same **module**, or in the same **package** if you
  don't use modules.
- Each permitted subtype must say how it continues the hierarchy:
  - `final`: no further subtypes. Records and enums are implicitly final.
  - `sealed ... permits ...`: a closed sub-hierarchy.
  - `non-sealed`: open again, so anyone may extend it. A switch then needs a case for
    that type itself, because the compiler can't know its subtypes.
- Works with interfaces (the usual choice with records) and abstract classes.
  [`Shape`](../examples/src/main/java/com/modernjava/examples/sealed/Shape.java) shows all three modifiers.
- Reflection: `Payment.class.isSealed()` and `getPermittedSubclasses()`.

## Switch expressions (Java 14)

```java
int days = switch (month) {
    case FEBRUARY -> 28;
    case APRIL, JUNE, SEPTEMBER, NOVEMBER -> 30;
    default -> 31;
};
```

- Arrow labels `->` never fall through, so you don't need `break`.
- A switch **expression** produces a value and must be exhaustive.
- In a block body, `yield` returns the value: `case X -> { var a = ...; yield a * 2; }`

## Pattern matching for instanceof (Java 16)

```java
if (event instanceof OrderAccepted accepted) {   // test and bind in one step
    use(accepted.order());                       // no cast
}
if (!(obj instanceof String s)) return;          // flow scoping: s is in scope after this line
```

The binding variable is only in scope where the match is definitely true. That makes the
classic copy-and-paste mistake impossible: testing for one type, then casting to another.

## Pattern matching for switch (Java 21)

```java
public long fee(Payment payment) {
    return switch (payment) {
        case Wire w when w.urgent() -> 4_000;            // guard
        case Wire w -> 2_500;
        case Sepa s when s.amountMinor() > 5_000_000 -> 100;
        case Sepa s -> 20;
        case Internal i -> 0;
    };                                                    // no default: exhaustive over the sealed type
}
```

**Rules:**

- **Exhaustiveness.** A switch over a sealed type with patterns must cover every permitted
  subtype, or it doesn't compile. **Don't add `default`**: it would silence the check you
  want. If a new subtype is added in a *separately compiled* jar, the compiler-generated
  default throws `MatchException` at runtime.
- **Order and dominance.** Cases are tried top to bottom. A case that can never match
  because an earlier case covers it (for example `case Wire w` before `case Wire w when ...`)
  is a compile error.
- **Guards.** `when <boolean>` refines a pattern. If the guard fails, matching moves on to
  the next case.
- **Null.** A switch throws `NullPointerException` on null, as before, *unless* it has
  `case null` (which you can combine as `case null, default ->`).
- Patterns work on any reference type, not only sealed ones, but you only get
  exhaustiveness checking for sealed hierarchies and enums.
- **Switch statements** that use patterns must also be exhaustive.

### Before and after

```java
// Java 11 (LegacyFeeCalculator)
if (payment instanceof Wire) {
    Wire wire = (Wire) payment;
    return wire.urgent() ? 4_000 : 2_500;
} else if (payment instanceof Sepa) {
    ...
}
throw new IllegalArgumentException("Unknown payment: " + payment);   // found at runtime
```

## Design guidance

- **Sealed interface plus records** is the default way to model "one of these shapes of
  data" (an algebraic data type). Put the records inside the interface when they are small.
- Prefer **behaviour in a switch** (data-oriented) when the set of *operations* changes
  more often than the set of types, for example reporting, risk or formatting. Prefer
  **polymorphic methods** when types change more often than operations. Sealed types make
  the first style safe.
- Keep the shared accessors on the interface (`String orderId()`) so code that doesn't
  care about the case doesn't need a switch.

## Pitfalls

1. **A `default` on a sealed switch** hides the very compile error you wanted.
2. **Enum switches:** an old-style switch statement over an enum is not checked for
   exhaustiveness, but a switch *expression* is.
3. **Guards with side effects:** keep them pure. They may be evaluated for cases that end
   up not matching.
4. **Changing the permitted subtypes is a breaking change** for every exhaustive switch in
   client code. That is the point, but plan for it in shared libraries.

## Performance notes

Pattern switches compile to an `invokedynamic` call (`SwitchBootstraps.typeSwitch`) that
tests the cases in order. Don't assume it is free, and don't assume it is slow: **measure**.
A quick run of `DispatchBenchmark` (step 4) on JDK 25 gave about 0.6 ns per event for all
three styles when only one event type occurs. With four types mixed, it gave roughly 1.5 ns
for an `instanceof` chain, 3 ns for the pattern switch and 9 ns for a megamorphic virtual
call. On a hot path such as a matching engine's event loop, a few nanoseconds can matter,
and note 12 shows how to measure them properly. Everywhere else, take the compile-time
safety.

## The exercise: E02

**Goal:** make `OrderEvent` a sealed type so that a forgotten event is a compile error,
and fix the bug where one was forgotten.

**What the failing tests check:**

| Test | Why it fails today |
|------|--------------------|
| `orderEventIsSealed` | It is an open abstract class. |
| `onlyTheKnownEventsArePermitted` | No `permits` list. |
| `describesExpiredOrders` | `OrderBook.endOfDay()` emits `OrderExpired`, but `EventDescriber` was never updated and throws at runtime. |

**Steps:**

1. Run `./mvnw -pl app test -Pexercises -Dgroups=e02`.
2. Turn `OrderEvent` into a `sealed interface` with `String orderId()`, and turn the five
   events into records that implement it. `OrderAccepted(Order order)` can implement
   `orderId()` as `order.orderId()`.
3. Rewrite `EventDescriber.describe` as a `switch` expression with **no default**. First
   leave out the `OrderExpired` case and watch the compiler complain. That's the point.
4. Expected text: `EXPIRED B1 (5 left)`.
5. Fix the call sites (`getReason()` becomes `reason()`, and so on), run `./mvnw verify`,
   remove the `@Tag` lines and open a PR.

**Leave `ActivitySummariser` alone.** It is exercise 3, and its bug stays until then.
