package com.modernjava.examples.textblocks;

/** Text block examples: templates for SQL, JSON and a FIX-style log line. */
public final class Templates {

    private Templates() {
    }

    /** Incidental indentation (shared by every line) is stripped; relative indentation stays. */
    public static final String OPEN_ORDERS_SQL = """
            SELECT order_id, symbol, side, price, quantity
              FROM orders
             WHERE status = 'OPEN'
               AND trader_id = ?
            """;

    /** Placeholders filled with {@link String#formatted}. Quotes need no escaping. */
    private static final String QUOTE_JSON = """
            {"symbol": "%s", "bid": %d, "ask": %d}""";

    public static String quoteJson(String symbol, long bid, long ask) {
        return QUOTE_JSON.formatted(symbol, bid, ask);
    }

    /** A backslash at the end of a line joins it to the next: one long line, written readably. */
    public static final String LONG_LOG_LINE = """
            8=FIX.4.4|35=D|49=DESK|56=VENUE|\
            11=ORD-1|55=VOD.L|54=1|38=100|44=101.5|\
            40=2|59=0""";

    /** \s keeps trailing spaces, which are otherwise stripped. */
    public static final String FIXED_WIDTH = """
            VOD.L \s
            BARC.L\s
            """;
}
