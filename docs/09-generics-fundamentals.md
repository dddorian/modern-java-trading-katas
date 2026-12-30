# 09 · Generics fundamentals

**Since:** Java 5 ([JSR 14](https://jcp.org/en/jsr/detail?id=14)), with diamond in Java 7,
diamond with anonymous classes in Java 9 ([JEP 213](https://openjdk.org/jeps/213)) and `var`
in Java 10 ([JEP 286](https://openjdk.org/jeps/286)) · **Exercise:** `E09GenericTypesTest`
**Examples:** [`examples/.../generics`](../examples/src/main/java/com/modernjava/examples/generics) and
[`GenericsExamplesTest`](../examples/src/test/java/com/modernjava/examples/generics/GenericsExamplesTest.java)

Generics themselves are old, but the rest of modern Java leans on them. Generic records,
generic sealed types, `var`, stream collectors, `Optional` and the structured concurrency
`Joiner<T, R>` are all generic. This note covers what you need to read and write that code
with confidence. Note 10 covers wildcards and type tokens, and note 11 covers how generics
combine with records, sealed types and patterns.

## Why it matters

Without type parameters, a container holds `Object`, and **every read is a cast**. The
compiler can't check that what you put in is what you take out, so a mistake shows up as a
`ClassCastException` at the *read site*, often far from the line that caused it:

```java
LastValueCache counts = new LastValueCache();   // raw
counts.put("VOD.L", 1);                          // autoboxes to Integer
Long n = (Long) counts.get("VOD.L");             // ClassCastException, here, much later
```

With `LastValueCache<String, Long>`, the `put` of an `Integer` is a **compile error**.

## Generic types

```java
public final class LastValueCache<K, V> {        // K and V are type parameters
    private final Map<K, V> values = new HashMap<>();
    public void put(K key, V value) { values.put(key, value); }
    public Optional<V> get(K key)  { return Optional.ofNullable(values.get(key)); }
}

LastValueCache<String, Long> mids = new LastValueCache<>();   // <String, Long> are type arguments
```

- Naming conventions: `T` (type), `E` (element), `K` and `V` (key and value), `R` (result),
  and `U`, `S` for extra types.
- **Diamond** `<>` infers the type arguments from the target. Since Java 9 it also works with
  anonymous classes (`new Comparator<>() { ... }`).
- **`var`** keeps the full generic type: `var prices = new ArrayList<Long>()` is an
  `ArrayList<Long>`. Don't combine `var` with diamond (`var list = new ArrayList<>()`), because
  that gives you an `ArrayList<Object>`.
- Type arguments must be reference types. Use `List<Long>`, not `List<long>`, which means
  boxing. Primitive specialisation is part of Project Valhalla and is not in Java 25.

## Generic methods

A method can declare its own type parameters, before the return type:

```java
public static <A, B> Pair<A, B> of(A first, B second) { return new Pair<>(first, second); }

public <C> Pair<A, C> mapSecond(Function<? super B, ? extends C> mapper) { ... }
```

Type arguments are inferred from the arguments and from the target type. Explicit type
arguments (`Pair.<String, Long>of(...)`) are rarely needed, but they help when inference
picks `Object`, for example `Joiner.<Quote>anySuccessfulResultOrThrow()`.

## Bounded type parameters

```java
<T extends Comparable<? super T>> T max(Collection<? extends T> items)   // upper bound
<T extends Number & Comparable<T>> T clamp(T value, T low, T high)       // several bounds: one class first, then interfaces
```

Inside the method you may call anything the bound declares (`compareTo`, `doubleValue`). The
`? super T` in `Comparable<? super T>` lets the method accept types that inherit `compareTo`
from a supertype. For example, `java.sql.Timestamp` is `Comparable<Date>`, not
`Comparable<Timestamp>`.

## Type erasure

Generics are a **compile-time** feature. The compiler checks the types, inserts casts, and
then **erases** type arguments from the bytecode: `List<String>` and `List<Long>` are the same
`ArrayList.class` at runtime. Consequences:

| You can't | Because | Instead |
|-----------|---------|---------|
| `new T()` or `new T[n]` | T is unknown at runtime | Take a `Supplier<T>` or an `IntFunction<T[]>` (`String[]::new`) |
| `x instanceof List<String>` | The argument is erased | `instanceof List<?>`, or check the elements |
| Overload `f(List<String>)` and `f(List<Long>)` | Same erasure | Use different names |
| Use `T` in a static context | Type parameters belong to instances | Make the static method generic itself |
| Catch a `T extends Exception` | Erased | Catch the bound |

Reflection can still read **declared** generic types, such as a field's
`LastValueCache<String, Long>`, through `Field.getGenericType()`. The exercise tests use that
to check your declarations.

## Raw types

A raw type is a generic type used without type arguments (`List`, `LastValueCache`). Raw types
exist only for compatibility with pre-Java 5 code:

- The compiler switches off generic checking for them and warns (`-Xlint:rawtypes,unchecked`).
- Putting the wrong type into a generic collection through a raw reference is **heap
  pollution**. Nothing fails until someone reads it.
- **Never use raw types in new code.** `List<?>` means "a list of some unknown type" and stays
  type-safe. Raw `List` means "turn off checking".

## Pitfalls

1. **Suppressing warnings broadly.** `@SuppressWarnings("unchecked")` on a whole class hides
   real bugs. Put it on the smallest scope, with a comment that explains why the cast is safe.
2. **`var` with diamond** infers `Object`.
3. **Boxing on hot paths.** `LastValueCache<String, Long>` boxes every value. That's fine for a
   UI cache. For a market data hot path, prefer primitive-specialised structures (for example
   `long[]` indexed by instrument id, or Agrona and Eclipse Collections primitive maps).
4. **`Optional<V>` returns** allocate when non-empty. Same trade-off.

## The exercise: E09

**Goal:** turn the raw `LastValueCache` into `LastValueCache<K, V>` and let the compiler find
the bug in `MarketDataHandler`.

**What the failing tests check:**

| Test | Why it fails today |
|------|--------------------|
| `countsTradesPerSymbol` | `onTrade` stores trade counts as `Integer` and `tradeCount` reads them as `Long`: `ClassCastException`. |
| `lastValueCacheDeclaresKeyAndValueTypeParameters` | No type parameters. |
| `theHandlerUsesParameterizedCachesNotRawOnes` | Fields are raw. |

**Steps:**

1. Run `./mvnw -pl app test -Pexercises -Dgroups=e09`.
2. Add `<K, V>` to `LastValueCache`, and remove the `@SuppressWarnings`.
3. Declare the handler's caches as `LastValueCache<String, Long>`. The `Integer` line no
   longer compiles, which is the point. Fix it without a cast.
4. Optional: return `Optional<V>` from `get`, and add a `merge` so `onTrade` becomes one line.
5. `./mvnw verify`, remove the tags, open a PR.
