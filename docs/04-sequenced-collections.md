# 04 · Sequenced collections

**Final in:** Java 21 ([JEP 431](https://openjdk.org/jeps/431)) · **Exercise:** `E04SequencedCollectionsTest`
**Examples:** [`PriceHistory`](../examples/src/main/java/com/modernjava/examples/sequenced/PriceHistory.java) and
[`SequencedExamplesTest`](../examples/src/test/java/com/modernjava/examples/sequenced/SequencedExamplesTest.java)

## Why it matters

Before Java 21, every ordered collection had its own way to reach its ends:

| Collection | First element | Last element |
|------------|---------------|--------------|
| `List` | `list.get(0)` | `list.get(list.size() - 1)` |
| `Deque` | `deque.getFirst()` | `deque.getLast()` |
| `SortedSet` | `set.first()` | `set.last()` |
| `LinkedHashSet` | `set.iterator().next()` | iterate the whole set |
| `LinkedHashMap` | `map.entrySet().iterator().next()` | iterate the whole map |

Index arithmetic like `size() - 1` is where off-by-one and wrong-end bugs live, and showing
a list newest first meant copying it and calling `Collections.reverse`.

Java 21 adds three interfaces that put one vocabulary on all of them.

## The interfaces

```java
interface SequencedCollection<E> extends Collection<E> {
    SequencedCollection<E> reversed();
    void addFirst(E e);   void addLast(E e);
    E getFirst();         E getLast();
    E removeFirst();      E removeLast();
}
interface SequencedSet<E> extends SequencedCollection<E>, Set<E> { SequencedSet<E> reversed(); }
interface SequencedMap<K, V> extends Map<K, V> {
    SequencedMap<K, V> reversed();
    Map.Entry<K, V> firstEntry();      Map.Entry<K, V> lastEntry();
    Map.Entry<K, V> pollFirstEntry();  Map.Entry<K, V> pollLastEntry();
    V putFirst(K k, V v);              V putLast(K k, V v);
    SequencedSet<K> sequencedKeySet(); SequencedCollection<V> sequencedValues();
    SequencedSet<Map.Entry<K, V>> sequencedEntrySet();
}
```

Retrofitted into the hierarchy: `List` and `Deque` are `SequencedCollection`s;
`LinkedHashSet`, `SortedSet` and `NavigableSet` are `SequencedSet`s; `LinkedHashMap`,
`SortedMap` and `NavigableMap` are `SequencedMap`s. `HashSet` and `HashMap` are not,
because they have no defined order.

```java
List<String> venues = new ArrayList<>(List.of("LSE", "CHIX", "TRQ"));
venues.getFirst();          // "LSE"   (was venues.get(0))
venues.getLast();           // "TRQ"   (was venues.get(venues.size() - 1))
venues.addFirst("BATS");
venues.removeLast();
```

## `reversed()` is a view

`reversed()` doesn't copy. It returns a **live view** in the opposite order, and writes
through it change the original:

```java
List<Integer> numbers = new ArrayList<>(List.of(1, 2, 3));
List<Integer> reversed = numbers.reversed();
numbers.add(4);
reversed.addFirst(5);       // adds at the END of numbers
// reversed = [5, 4, 3, 2, 1], numbers = [1, 2, 3, 4, 5]
```

To hand out a read-only live view, wrap it:

- `Collections.unmodifiableList(list.reversed())` for a `List`
- `Collections.unmodifiableSequencedCollection(...)`, `unmodifiableSequencedSet(...)` and
  `unmodifiableSequencedMap(...)`, also new in Java 21

To get a snapshot instead, copy it: `List.copyOf(list.reversed())`.

## Behaviour to know

- **Empty collections:** `getFirst()` and `getLast()` throw `NoSuchElementException`.
  They don't return `null`. Check `isEmpty()` first, or wrap the result in an `Optional`.
- **`LinkedHashSet.addFirst(x)`** moves `x` to the front if it is already present, which
  makes a simple most-recently-used list. `LinkedHashMap.putFirst` and `putLast` move
  existing keys in the same way.
- **Sorted collections** (`TreeSet`, `TreeMap`) decide the order themselves, so `addFirst`,
  `addLast`, `putFirst` and `putLast` throw `UnsupportedOperationException`. The read
  methods (`getFirst`, `firstEntry`, `reversed`) work.
- **Unmodifiable lists** (`List.of`) support the read methods, and `reversed()` on them is
  also unmodifiable.

## Performance notes

- `ArrayList.removeFirst()` is **O(n)**, because it shifts the backing array. That's fine
  for a 50-element tape on a UI thread, and not for a hot market data path. There, use
  `ArrayDeque` (O(1) at both ends) or a fixed-size ring buffer that doesn't allocate.
- `ArrayDeque.reversed()` is a `Deque`, not a `List`, so you can't hand it out as `List`
  without copying. Choose the type by what callers need.
- Views cost nothing to create, but a view over a mutable collection is not thread-safe.
  Use it from one thread only (for example the UI thread), or take a snapshot.

## The exercise: E04

**Goal:** fix `TradeTape`, which keeps the last N trades for the "time and sales" panel,
using the sequenced methods so that each end has a name.

**What the failing tests check:**

| Test | Why it fails today |
|------|--------------------|
| `dropsTheOldestTradeWhenFull` | `add` evicts with `trades.remove(trades.size() - 1)`, which drops the *newest* trade. A classic wrong-end bug. |
| `newestFirstIsALiveViewNotACopy` | `newestFirst()` copies and reverses on every call, so the screen's list never updates. |
| `newestFirstCannotBeModifiedByTheScreen` | Already passes. Keep it passing. |

**Steps:**

1. Run `./mvnw -pl app test -Pexercises -Dgroups=e04`.
2. Use `addLast`, `removeFirst`, `getFirst` and `getLast`. Replace the copy with a read-only
   view over `trades.reversed()`. You can create the views once, in field initialisers.
3. `./mvnw verify`, remove the tags, open a PR.

**Think about:** what happens if the screen reads `newestFirst()` on the UI thread while
the market data thread calls `add`? What would you change if it did? (Step 3 of the plan
comes back to this.)
