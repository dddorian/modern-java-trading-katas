# 05 · Text blocks

**Final in:** Java 15 ([JEP 378](https://openjdk.org/jeps/378)); `String.formatted`,
`stripIndent` and `translateEscapes` came with it · **Exercise:** `E05TextBlocksTest`
**Examples:** [`Templates`](../examples/src/main/java/com/modernjava/examples/textblocks/Templates.java) and
[`TextBlocksExamplesTest`](../examples/src/test/java/com/modernjava/examples/textblocks/TextBlocksExamplesTest.java)

## Why it matters

SQL, JSON, FIX test messages, email templates and expected test output used to look like this:

```java
String expected = "{\n"
        + "  \"reportDate\": \"2026-12-18\",\n"
        + "  \"tradeCount\": 2,\n"
```

That is hard to read, hard to diff, and easy to get wrong (a missing `\n` or a stray
space). A **text block** is a multi-line string literal that looks like its output:

```java
String expected = """
        {
          "reportDate": "2026-12-18",
          "tradeCount": 2,
        """;
```

## Syntax

- It opens with `"""` followed by a **line break**. Content can't start on the same line.
- It closes with `"""`.
- The result is an ordinary `String` constant, interned like any other literal. There is
  no runtime cost.

## How indentation is handled

The compiler removes **incidental** indentation, which is the whitespace common to every
line, and keeps **relative** indentation:

```java
public static final String OPEN_ORDERS_SQL = """
        SELECT order_id, symbol, side, price, quantity
          FROM orders
         WHERE status = 'OPEN'
           AND trader_id = ?
        """;
// "SELECT order_id, ...\n  FROM orders\n WHERE status = 'OPEN'\n   AND trader_id = ?\n"
```

**The closing delimiter counts as a line.** Its position takes part in finding the common
indentation:

```java
String a = """
        hello
        """;      // "hello\n": the closing """ on its own line adds a final newline
String b = """
        hello""";  // "hello": no final newline
String c = """
          two spaces kept
        """;      // "  two spaces kept\n": closing """ is 2 columns further left
```

## Escapes

| Escape | Effect |
|--------|--------|
| `\` at end of line | Joins the line to the next, with no newline. Writes a long one-line string readably. |
| `\s` | A single space that is **not** stripped. Use it to keep trailing spaces, which are otherwise removed. |
| `"` and `""` | Need no escaping. Only `"""` inside the block needs one: `\"""`. |
| `\n`, `\t`, `\"` | Work as in ordinary strings. |

```java
public static final String LONG_LOG_LINE = """
        8=FIX.4.4|35=D|49=DESK|56=VENUE|\
        11=ORD-1|55=VOD.L|54=1|38=100|44=101.5|\
        40=2|59=0""";
```

**Line endings are always `\n`**, whatever the source file uses (CRLF on Windows). The
compiler normalises them, so a test written on Windows passes on Linux CI.

## Filling in values

Java has no string interpolation. String templates were previewed in Java 21 and 22, then
**withdrawn**. Use `String.formatted`, the instance form of `String.format`:

```java
private static final String QUOTE_JSON = """
        {"symbol": "%s", "bid": %d, "ask": %d}""";

QUOTE_JSON.formatted("VOD.L", 100, 102);
```

For repeated rows, format each row and join them (`Collectors.joining`), then put the
result into an outer template.

## Pitfalls

1. **`%n` in `formatted` is the platform line separator**, which is `\r\n` on Windows. Text
   blocks always produce `\n`, so mixing the two gives you mixed line endings and tests
   that pass on Linux and fail on Windows. Use `\n` in format strings next to text blocks.
2. **Trailing spaces are stripped silently.** If they matter, as in fixed-width files, use `\s`.
3. **Tabs versus spaces:** both count as one whitespace character when the compiler finds
   the common indentation. Mixing them gives surprising results, so use spaces.
4. **Not for building large documents at runtime.** A text block is a constant. For real
   JSON use a library such as Jackson. Text blocks are best for templates, SQL and test fixtures.
5. **`%` in content:** when you call `formatted`, a literal percent sign must be written `%%`.

## Related methods (Java 12 to 15)

- `"text".indent(n)` adds or removes `n` spaces on every line, and normalises line endings.
- `stripIndent()` applies the text block indentation algorithm to any string.
- `translateEscapes()` interprets `\n`, `\t` and the other escapes in a string read at runtime.
- `String.lines()` (Java 11) is useful for asserting on multi-line output line by line.

## The exercise: E05

**Goal:** write the end-of-day email that `TradeReportFormatter.toEmail` currently throws
for, using text block templates. Then, optionally, rewrite `toJson` the same way, and the
existing `TradeReportFormatterTest` will tell you whether you broke it.

**What the failing tests check:** the exact email text for a day with trades (symbols padded
to the longest symbol, then totals) and for a day without trades. The expected values in the
test are themselves text blocks. Read them first.

**Steps:**

1. Run `./mvnw -pl app test -Pexercises -Dgroups=e05`.
2. Write `toEmail` with templates held in `private static final String` text blocks, filled
   with `formatted`. Watch pitfall 1.
3. Optional: rewrite `toJson` with text blocks and keep `TradeReportFormatterTest` green.
4. `./mvnw verify`, remove the tags, open a PR.
