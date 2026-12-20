package com.modernjava.examples.textblocks;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class TextBlocksExamplesTest {

    @Test
    void incidentalIndentationIsRemovedAndRelativeIndentationKept() {
        assertThat(Templates.OPEN_ORDERS_SQL).isEqualTo(
                "SELECT order_id, symbol, side, price, quantity\n"
                        + "  FROM orders\n"
                        + " WHERE status = 'OPEN'\n"
                        + "   AND trader_id = ?\n");
    }

    @Test
    void closingDelimiterOnItsOwnLineAddsAFinalNewline() {
        String withNewline = """
                hello
                """;
        String withoutNewline = """
                hello""";

        assertThat(withNewline).isEqualTo("hello\n");
        assertThat(withoutNewline).isEqualTo("hello");
    }

    @Test
    void theClosingDelimiterPositionControlsIndentation() {
        String indented = """
                  two spaces kept
                """;

        assertThat(indented).isEqualTo("  two spaces kept\n");
    }

    @Test
    void formattedFillsPlaceholders() {
        assertThat(Templates.quoteJson("VOD.L", 100, 102))
                .isEqualTo("{\"symbol\": \"VOD.L\", \"bid\": 100, \"ask\": 102}");
    }

    @Test
    void backslashJoinsLines() {
        assertThat(Templates.LONG_LOG_LINE)
                .isEqualTo("8=FIX.4.4|35=D|49=DESK|56=VENUE|11=ORD-1|55=VOD.L|54=1|38=100|44=101.5|40=2|59=0");
    }

    @Test
    void escapedSpaceKeepsTrailingWhitespace() {
        assertThat(Templates.FIXED_WIDTH).isEqualTo("VOD.L  \nBARC.L \n");
    }

    @Test
    void lineEndingsAreAlwaysLineFeedWhateverTheSourceFileUses() {
        assertThat(Templates.OPEN_ORDERS_SQL).doesNotContain("\r");
    }

    @Test
    void percentNInFormattedIsThePlatformSeparatorNotLineFeed() {
        String text = "a%nb".formatted();

        assertThat(text).isEqualTo("a" + System.lineSeparator() + "b");
    }
}
