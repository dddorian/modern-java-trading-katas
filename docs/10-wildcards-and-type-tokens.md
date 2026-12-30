# 10 · Wildcards, variance and type tokens

**Since:** Java 5 · **Exercise:** `E10TypeTokensAndWildcardsTest`
**Examples:** [`GenericMethods`](../examples/src/main/java/com/modernjava/examples/generics/GenericMethods.java),
[`TypeSafeRegistry`](../examples/src/main/java/com/modernjava/examples/generics/TypeSafeRegistry.java) and
[`GenericsExamplesTest`](../examples/src/test/java/com/modernjava/examples/generics/GenericsExamplesTest.java)

## Why it matters

Generic types are **invariant**: a `List<TradeExecuted>` is *not* a `List<OrderEvent>`, even
though a `TradeExecuted` is an `OrderEvent`. If it were, you could add an `OrderRejected` to
a list of trades through the supertype reference. Arrays made that mistake (`Object[] a = new
String[1]; a[0] = 1;` throws `ArrayStoreException`), and generics don't repeat it.

Invariance is safe, but it makes APIs too strict. **Wildcards** let you relax it exactly where
it is safe, so callers can pass a `Consumer<OrderEvent>` where you asked for a listener of
`TradeExecuted`.

## The three wildcards

| Wildcard | Read as | You can safely | Typical use |
|----------|---------|----------------|-------------|
| `List<? extends Number>` | "some list of a subtype of Number" | **read** elements as `Number` | input you only consume from |
| `List<? super Integer>` | "some list of a supertype of Integer" | **write** `Integer`s into it | output you only add to |
| `List<?>` | "a list of some unknown type" | read as `Object` | code that doesn't care about the type, such as `size()` |

### PECS: Producer `extends`, Consumer `super`

If a parameter *produces* `T`s for you to read, use `? extends T`. If it *consumes* `T`s you
give it, use `? super T`:

```java
public static <T> void copy(List<? extends T> source, List<? super T> target) {
    for (T item : source) target.add(item);
}
copy(List.of(1, 2, 3), new ArrayList<Number>());   // T = Integer
```

The JDK is full of this. `Collections.copy(List<? super T>, List<? extends T>)`,
`Stream.map(Function<? super T, ? extends R>)`, `Comparator.comparing(Function<? super T, ? extends U>)`.
A functional interface parameter is almost always `? super` for what it takes and
`? extends` for what it returns.

**Rules of thumb:**

- Use wildcards in **parameters**, not in return types. A `List<? extends Foo>` return value
  forces every caller to deal with the wildcard.
- If a type parameter appears **only once** in a signature, a wildcard is usually clearer:
  `void printAll(List<?> items)` rather than `<T> void printAll(List<T> items)`.

### Wildcard capture

You can't add to a `List<?>`, not even an element you just read from it. A private generic
helper "captures" the unknown type and gives it a name:

```java
public static void swap(List<?> list, int i, int j) { swapCaptured(list, i, j); }
private static <T> void swapCaptured(List<T> list, int i, int j) { ... }
```

## Type tokens

Because of erasure, a method can't find out its `T` at runtime. When it needs to, for
dispatch, casting or deserialising, pass a `Class<T>`, which is called a **type token**:

```java
public <T> T lookup(Class<T> type) {
    return type.cast(services.get(type));   // a checked cast: no warning, and it fails fast
}
```

- `type.isInstance(obj)` is the runtime version of `obj instanceof T`. It is true for
  subtypes, which is usually what you want.
- `type.cast(obj)` returns a `T` or throws `ClassCastException`. It is safe, unlike an
  unchecked `(T) obj`, which checks nothing at that point.
- `obj.getClass() == type` matches the **exact** class only, so subtypes are left out. That
  is a common dispatch bug, and it is the one in exercise 10.
- Limitation: `Class<T>` can't express `List<String>`, only `List`. For full generic types,
  libraries use "super type tokens" (`new TypeReference<List<String>>() {}` in Jackson),
  which read the generic superclass through reflection.

Pairing the token with the listener in a small generic record keeps everything typed without
any unchecked casts:

```java
private record Subscription<E extends OrderEvent>(Class<E> type, Consumer<? super E> listener) {
    void deliver(OrderEvent event) {
        if (type.isInstance(event)) listener.accept(type.cast(event));
    }
}
```

## Generic varargs and `@SafeVarargs`

`<T> List<T> listOf(T... items)` really receives an `Object[]` (or the erasure of `T`), so
the compiler warns about possible **heap pollution**. If the method only reads the array and
neither stores it nor returns it, mark it `@SafeVarargs`. This is allowed on static, final and
private methods and on constructors. `List.of` and `Stream.of` do this.

## Pitfalls

1. **`getClass() ==` instead of `isInstance`** for type dispatch.
2. **Unchecked casts `(T) obj`** compile to nothing. The `ClassCastException` appears later,
   wherever the value is used. Prefer `Class.cast`.
3. **Over-wildcarding.** `Map<? extends K, ? extends V>` everywhere makes APIs unreadable.
   Apply PECS to parameters that are actually read from or written to.
4. **Returning `T[]` from a generic class** that stores `(T[]) new Object[n]`: the caller's
   `String[] s = box.toArray()` throws `ClassCastException`. Take an `IntFunction<T[]>`.

## The exercise: E10

**Goal:** make `EventBus.subscribe` precise and fix its dispatch.

**What the failing tests check:**

| Test | Why it fails today |
|------|--------------------|
| `aListenerForASupertypeReceivesEverySubtype` | `publish` looks up listeners by `event.getClass()`, so a listener for `OrderEvent.class` never matches. |
| `subscribeOnlyAcceptsOrderEventTypes` | `<E>` is unbounded, so `subscribe(String.class, ...)` compiles. |
| `subscribeAcceptsAListenerForAnySupertypeOfE` | `Consumer<E>` rejects a `Consumer<OrderEvent>` for `TradeExecuted.class`. |

**Steps:**

1. Run `./mvnw -pl app test -Pexercises -Dgroups=e10`.
2. Change the signature to `<E extends OrderEvent> void subscribe(Class<E> type, Consumer<? super E> listener)`.
3. Dispatch with `isInstance` and `cast` on the token. Can you remove the unchecked cast
   and the `@SuppressWarnings`? (Hint: a small generic record.)
4. Think about thread safety. Listeners may subscribe while events are being published. What
   collection fits a list that is read often and written rarely?
5. `./mvnw verify`, remove the tags, open a PR.
