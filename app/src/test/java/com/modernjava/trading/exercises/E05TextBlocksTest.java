package com.modernjava.trading.exercises;

import com.modernjava.trading.domain.Trade;
import com.modernjava.trading.report.TradeReportFormatter;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Exercise 5: text blocks. Read docs/05-text-blocks.md first.
 *
 * <p>Run with {@code ./mvnw -pl app test -Pexercises -Dgroups=e05}.
 */
@Tag("exercise")
@Tag("e05")
@DisplayName("Exercise 5: text blocks")
class E05TextBlocksTest {

    private final TradeReportFormatter formatter = new TradeReportFormatter();

    @Test
    void writesTheEndOfDayEmail() {
        List<Trade> trades = List.of(
                new Trade(1, "VOD.L", "B1", "S1", 100, 10),
                new Trade(2, "BARC.L", "B2", "S1", 101, 5));

        String expected = """
                Subject: End-of-day trades, 2026-12-18

                Hi Alice,

                There were 2 trades today:

                  #1  VOD.L   10 @ 100
                  #2  BARC.L  5 @ 101

                Total quantity: 15
                Total notional: 1505 ticks

                This is an automated message from the trading desk.
                """;

        assertThat(formatter.toEmail("2026-12-18", "Alice", trades)).isEqualTo(expected);
    }

    @Test
    void writesAShortEmailWhenThereWereNoTrades() {
        String expected = """
                Subject: End-of-day trades, 2026-12-18

                Hi Alice,

                There were no trades today.

                This is an automated message from the trading desk.
                """;

        assertThat(formatter.toEmail("2026-12-18", "Alice", List.of())).isEqualTo(expected);
    }
}
