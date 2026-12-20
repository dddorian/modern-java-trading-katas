# 01 · Records

**Final in:** Java 16 ([JEP 395](https://openjdk.org/jeps/395)) · **Exercise:** `E01RecordsTest`
**Examples:** [`examples/.../records`](../examples/src/main/java/com/modernjava/examples/records) and
[`RecordsExamplesTest`](../examples/src/test/java/com/modernjava/examples/records/RecordsExamplesTest.java)

## Why it matters

In Java 11, a value type such as `Order` or `Trade` takes 60 to 80 lines: private final
fields, a constructor, getters, `equals`, `hashCode` and `toString`. That code tells you
nothing about the domain, and it rots. When someone adds a field, they have to remember
to update `equals`, `hashCode` and `toString` too, and code review rarely catches a miss.

A **record** declares the data and lets the compiler write the rest. Since the compiler
derives `equals` and `hashCode` from the components, those methods can't drift out of date.

```java
// Java 11: ~70 lines. Java 16+:
public record Trade(long tradeId, String symbol, String buyOrderId, String sellOrderId,
                    long priceTicks, long quantity) { }
```

## What the compiler generates

For `record Money(long minorUnits, Currency currency)` you get:

| Member | Generated as |
|--------|--------------|
| Fields | `private final long minorUnits; private final Currency currency;` |
| Canonical constructor | `Money(long minorUnits, Currency currency)` that assigns every field |
| Accessors | `minorUnits()` and `currency()`, with **no `get` prefix** |
| `equals` | true when the other object is the same record type and **every** component is equal (`==` for primitives, `Objects.equals` for references) |
| `hashCode` | derived from every component |
| `toString` | `Money[minorUnits=5, currency=GBP]` |

The class is implicitly `final` and extends `java.lang.Record`. Reflection can see that it
is a record: `Money.class.isRecord()` and `getRecordComponents()`.

## Rules

- **No other instance fields.** All the state lives in the components. Static fields and
  static methods are fine.
- **No `extends`.** A record already extends `Record`. It **can** `implement` interfaces,
  and this is how records fit into sealed hierarchies (note 02).
- **Fields are final.** No setters. To "change" a value, return a new record (see `withMinorUnits` below).
- You **may** declare your own constructors, methods, static factories and nested types,
  and you may override the generated accessors, `equals`, `hashCode` and `toString`. You
  rarely should.
- A record can be declared **locally** inside a method, which is handy for intermediate
  results in a stream pipeline.
- Records can be generic: `record Box<T>(T content)`.

## The compact constructor

Validation goes in a **compact constructor**. It has no parameter list, and the fields
are assigned automatically *after* its body runs:

```java
public record Money(long minorUnits, Currency currency) {

    public Money {
        Objects.requireNonNull(currency, "currency");
        if (minorUnits < 0) {
            throw new IllegalArgumentException("amount must not be negative: " + minorUnits);
        }
    }

    public static Money of(long minorUnits, String currencyCode) {
        return new Money(minorUnits, Currency.getInstance(currencyCode));
    }

    public Money plus(Money other) {
        if (!currency.equals(other.currency)) {
            throw new IllegalArgumentException("currency mismatch: " + currency + " vs " + other.currency);
        }
        return new Money(Math.addExact(minorUnits, other.minorUnits), currency);
    }

    public Money withMinorUnits(long newMinorUnits) {
        return new Money(newMinorUnits, currency);
    }
}
```

Inside the compact constructor the names `minorUnits` and `currency` are the
*parameters*. You may **reassign a parameter**, and the new value is what gets stored.
That is how you make a defensive copy:

```java
public record Basket(String name, List<String> symbols) {
    public Basket {
        Objects.requireNonNull(name, "name");
        symbols = List.copyOf(symbols);   // copies, rejects nulls, and is unmodifiable
    }
}
```

You cannot assign `this.symbols` in a compact constructor. That is a compile error.

## Pitfalls

1. **Records are only shallowly immutable.** A `List`, array or `Date` component can still
   be changed by whoever holds a reference to it. Without `List.copyOf`, the caller can
   change your "immutable" value after constructing it, and its `equals` and `hashCode`
   change with it. A record used as a `HashMap` key is then silently lost. The
   `withoutTheCopyTheRecordIsOnlyShallowlyImmutable` example test shows this.
   - `List.copyOf` returns the same instance if the list is already unmodifiable, so the
     copy is free when callers pass `List.of(...)`.
   - `Collections.unmodifiableList(list)` is **not** a copy. It is a read-only *view*,
     and changes to `list` still show through it.
2. **Array components compare by identity.** `equals` uses `Objects.equals`, which means
   `==` for arrays. Prefer `List`, or override `equals`, `hashCode` and `toString`.
3. **Renaming breaks callers.** `getOrderId()` becomes `orderId()`. Use your IDE's
   *Convert to record* refactoring, which updates call sites. Libraries such as Jackson 2.12+
   and most mapping tools understand records natively.
4. **Don't put business invariants in an overridden accessor.** Validate in the
   constructor so that an invalid instance can never exist.
5. **Serialization:** records serialize through the canonical constructor, so validation
   also runs on deserialization. That is safer than ordinary classes.

## Performance notes

- A record is an ordinary final class, with the same layout and allocation cost as the POJO
  it replaces. Records do not avoid allocation; value classes (Project Valhalla) will be
  a separate feature.
- The generated `equals`, `hashCode` and `toString` are wired up through `invokedynamic`
  (`ObjectMethods` bootstrap) and are JIT-friendly. They match hand-written code once warmed up.
- Compact object headers (Java 25, [JEP 519](https://openjdk.org/jeps/519), opt-in with
  `-XX:+UseCompactObjectHeaders`) shrink every object header, records included, from 12 to
  8 bytes. The performance step covers this.

## Related small features

- **Flexible constructor bodies** (Java 25, [JEP 513](https://openjdk.org/jeps/513)): in an
  ordinary class you can now run statements, such as validation, *before* calling
  `super(...)` or `this(...)`, as long as they don't use `this`. In a record, a
  non-canonical constructor must still delegate to `this(...)`, and it can now validate first.
- **`var`** (Java 10) works well with records: `var order = event.order();`

## The exercise: E01

**Goal:** turn the hand-written value classes into records and let the compiler fix the
bugs that hand-written code let in.

**Classes:** `Order`, `Trade`, `PriceLevel`, `Quote` and `AggregatedQuote`.

**What the failing tests check:**

| Test | Why it fails today |
|------|--------------------|
| `valueTypesAreRecords` | They are classes. |
| `tradesThatDifferOnlyInTheSellOrderAreNotEqual` | Someone forgot `sellOrderId` in `Trade.equals` and `hashCode`. |
| `aggregatedQuotesWithTheSameDataAreEqual` | `AggregatedQuote` never got an `equals`. |
| `aggregatedQuoteDoesNotChangeWhenTheCallerLaterChangesItsVenueList` | `Collections.unmodifiableList` is a view, not a copy. |
| `orderRejectsABlankId` | A new rule: validate it in a compact constructor. |

**Steps:**

1. Run `./mvnw -pl app test -Pexercises -Dgroups=e01` and read the failures.
2. Convert each class to a record. Keep the `Objects.requireNonNull` checks in compact constructors.
3. Fix the call sites: `getOrderId()` becomes `orderId()`, and so on. Leave
   `OrderEvent.getOrderId()` alone for now, because exercise 2 replaces it.
4. Run the exercise again, then the whole build: `./mvnw verify`.
5. Delete the two `@Tag` lines from `E01RecordsTest` so it joins the normal build, and open a PR.

**Hint:** `AggregatedQuote` needs one line in its compact constructor.
