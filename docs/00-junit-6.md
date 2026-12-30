# 00 · JUnit 6 for JUnit 5 users

**Version used here:** JUnit 6.1.3 (Jupiter), with AssertJ 3.27 and Maven Surefire 3.7 ·
**Examples:** [`JUnit6FeaturesTest`](../examples/src/test/java/com/modernjava/examples/junit6/JUnit6FeaturesTest.java)
**Release notes:** [6.0.0](https://docs.junit.org/6.0.0/release-notes/), [6.1.0](https://docs.junit.org/6.1.0/release-notes.html)

Read this before the exercises. If you know JUnit 5 Jupiter, the main point is that **JUnit 6
is still Jupiter**. `@Test`, `@BeforeEach`, `@Nested`, `@ParameterizedTest`, extensions and
`Assertions` all work as before, in the same `org.junit.jupiter.*` packages. JUnit 6 is a
major version because it raises the baseline and removes deprecated APIs, not because the
programming model changed.

## What changed at the version level

| Area | JUnit 5 | JUnit 6 |
|------|---------|---------|
| Java baseline | Java 8 | **Java 17** (Kotlin 2.2 for Kotlin users) |
| Versioning | Platform 1.x, Jupiter 5.x and Vintage 5.x versioned separately | **One version for everything** (6.1.3), so one BOM covers it all |
| Build tools | Surefire 2.22+ | **Surefire and Failsafe 3.0.0 or later** |
| JUnit 4 (Vintage) | Supported | **Deprecated.** Migrate JUnit 4 tests. |
| Nullability | Undocumented | Annotated with **JSpecify** (`@Nullable`, `@NonNull`) throughout the API |

This project imports the BOM once in the parent `pom.xml`:

```xml
<dependency>
    <groupId>org.junit</groupId>
    <artifactId>junit-bom</artifactId>
    <version>${junit.version}</version>   <!-- 6.1.3 -->
    <type>pom</type>
    <scope>import</scope>
</dependency>
```

Then it depends on `org.junit.jupiter:junit-jupiter`, which brings the API, params and engine, with no version needed.

## Behaviour changes in 6.0 you might notice

- **Parameterized display names quote strings.** A `@ValueSource(strings = "VOD.L")` test
  is now displayed as `[1] "VOD.L"`, not `[1] VOD.L`. Special characters are escaped, so a
  string with a newline shows as `"a\nb"`. With the `-parameters` compiler flag, names show
  as `symbol = "VOD.L"`.
- **`@TestMethodOrder` and `@TestClassOrder` are inherited by `@Nested` classes.** To go back
  to the default order in an inner class, use `MethodOrderer.Default` or `ClassOrderer.Default`.
- **`@Nested` classes run in a deterministic but intentionally non-obvious order.** Don't
  rely on source order.
- **Stack traces are pruned** to start at your test method, so failures are easier to read.
- **CSV sources (`@CsvSource`, `@CsvFileSource`) now use FastCSV.** Extra characters after a
  closing quote are an error, and the `lineSeparator` attribute is gone (line endings are detected).
- **Invalid configuration values fail discovery**, instead of being silently ignored.

### Removed

- `MethodOrderer.Alphanumeric`: use `MethodOrderer.MethodName`.
- `junit-platform-runner` (`@RunWith(JUnitPlatform.class)`): use `@Suite` from `junit-platform-suite`.
- The `junit.jupiter.tempdir.scope` configuration parameter.
- `JRE.JAVA_8` to `JAVA_16` are deprecated, and the JRE range annotations now default to a minimum of `JAVA_17`.

## Features added since JUnit 5.10 that are worth knowing

If you last used JUnit 5.9 or 5.10, these came later (5.11 to 6.1) and are all available here.

### `@FieldSource` (5.11)

Supplies arguments from a field instead of a factory method:

```java
static final List<String> SYMBOLS = List.of("VOD.L", "BARC.L");

@ParameterizedTest
@FieldSource("SYMBOLS")
void everySymbolIsListed(String symbol) { ... }
```

### Named argument sets (5.11)

`Arguments.argumentSet(name, args...)` names a whole case, and the name becomes the display name:

```java
static Stream<Arguments> namedCases() {
    return Stream.of(argumentSet("small order", 10L), argumentSet("block trade", 1_000_000L));
}
```

### `@AutoClose` (5.11)

Closes an `AutoCloseable` field after each test (or after the class, for static fields), so
you don't need an `@AfterEach` just to call `close()`:

```java
@AutoClose
final ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor();
```

### `@ParameterizedClass` (5.13)

Runs **every test in a class** once per argument. Arguments are injected through
`@Parameter` fields or a constructor, and every argument source works (`@ValueSource`,
`@MethodSource`, `@CsvSource` and so on):

```java
@ParameterizedClass
@ValueSource(ints = {1, 4})
class AggregatorWithCarriers {
    @Parameter int carriers;

    @Test void answersEveryVenue() { ... }
    @Test void respectsTheTimeout() { ... }
}
```

### Other additions

| Feature | Since | What it does |
|---------|-------|--------------|
| Discovery issues | 5.13 | Problems such as a `private @Test` method or a wrong lifecycle signature are **reported** instead of the test being silently skipped. |
| `@SentenceFragment` | 5.13 | Custom fragments for the `IndicativeSentences` display name generator. |
| `MethodOrderer.Default` and `ClassOrderer.Default` | 6.0 | Restore default ordering, for example in a `@Nested` class. |
| `--fail-fast` and cancellation | 6.0 | The console launcher can stop at the first failure. Engines support a `CancellationToken`. |
| `@DefaultLocale` and `@DefaultTimeZone` | 6.1 | Set the default locale or time zone for a test and restore it afterwards (from JUnit Pioneer, in `org.junit.jupiter.api.util`). |
| `@SetSystemProperty` and `@ClearSystemProperty` | 6.1 | The same, for system properties. |
| `@TempDir` deletion strategy | 6.1 | Control what happens when cleanup fails, for example on Windows file locks. |
| `ExtensionContext.Store.computeIfAbsent` | 6.0 | Replaces `getOrComputeIfAbsent` for extension authors. |

## What the tests in this project use

Everything below already existed in JUnit 5. The table maps each feature to where you'll meet it.

| Feature | Where | Notes |
|---------|-------|-------|
| `@Test`, `@BeforeEach`, `@AfterEach` | everywhere | Test classes and methods can be package-private, and are here. |
| `@Nested` | `OrderBookTest`, example tests | Groups related tests in inner, non-static classes, each with its own setup. |
| `@DisplayName` | every exercise class | Gives readable names in reports, for example "Exercise 1: records". |
| `@Tag("exercise")` and `@Tag("e01")` | exercise classes | Surefire's `excludedGroups` skips `exercise` by default. `-Pexercises -Dgroups=e01` selects one exercise. Tags are matched with JUnit's tag expressions, so `-Dgroups="e01 \| e02"` also works. |
| `@ParameterizedTest(name = "{0} is a record")` | `E01RecordsTest` | `{0}` is the first argument, `{index}` the invocation number, `{arguments}` all of them. |
| `@ValueSource(classes = {...})` | `E01RecordsTest` | `@ValueSource` also takes `strings`, `ints`, `longs`, `doubles` and more. |
| `@MethodSource("fees")` with `Arguments.of(...)` | `SealedExamplesTest` | A static factory method returning `Stream<Arguments>`. |
| `assertTimeoutPreemptively(Duration, Executable)` | `E12AllocationFreeTest` | Runs the code in a **separate thread** and abandons it at the deadline. `assertTimeout` waits for completion and fails afterwards. Beware: preemptive mode breaks code that relies on `ThreadLocal`s or scoped values bound in the test thread. |
| `TestInfo` parameter | `JUnit6FeaturesTest` | Built-in parameter resolution: `TestInfo`, `TestReporter` and `RepetitionInfo` can be method parameters. |

### AssertJ, not JUnit assertions

The project's assertions come from **AssertJ** (`org.assertj.core.api.Assertions`), which is
independent of the JUnit version. The idioms you'll see:

```java
assertThat(events).containsExactly(a, b);                       // order matters
assertThat(venues).containsExactlyInAnyOrder("LSE", "CHIX");
assertThat(book.bestBid()).isNull();
assertThat(elapsed).isLessThan(Duration.ofSeconds(2));          // Comparable assertions
assertThat(p99).isCloseTo(9_900_000, Percentage.withPercentage(1));
assertThatThrownBy(() -> new Order(" ", ...))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessageContaining("orderId");
assertThat(quote).extracting("venue").isEqualTo("LSE");         // reads a getter or a record component by name
assertThat(fields).allSatisfy(f -> assertThat(f.getGenericType()).isInstanceOf(ParameterizedType.class));
assertThat(x).as("why this matters").isTrue();                  // a description shown on failure
```

`extracting("name")` is why several exercise tests compile both before and after you turn a
class into a record: it reads `getVenue()` or `venue()`, whichever exists.

## Running tests

```sh
./mvnw test                                              # everything except exercises
./mvnw -pl app test -Dtest=OrderBookTest                 # one class
./mvnw -pl app test -Dtest='OrderBookTest$Matching'      # one @Nested class
./mvnw -pl app test -Dtest='TradeTapeTest#*Capacity*'    # methods by pattern
./mvnw -pl app test -Dtest='OrderBookTest$Cancelling#cancelling*'   # methods in a @Nested class: name the inner class
./mvnw -pl app test -Pexercises -Dgroups=e01             # one exercise
```

## Pitfalls when moving from 5 to 6

1. **Old Surefire.** Versions before 3.0.0 aren't supported, and they may silently run zero tests.
2. **Mixing versions.** Don't pin `junit-jupiter-engine` 5.x next to the 6.x API. Use the BOM.
3. **Tests that depended on display names**, for example report parsing or snapshot tests, now
   see quoted strings.
4. **Ordering assumptions in `@Nested` classes**, now that orderers are inherited.
5. **JUnit 4 tests** still run on Vintage, with a deprecation notice. Plan to migrate them.
