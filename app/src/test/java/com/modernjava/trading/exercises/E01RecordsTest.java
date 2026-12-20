package com.modernjava.trading.exercises;

import com.modernjava.trading.book.PriceLevel;
import com.modernjava.trading.domain.Order;
import com.modernjava.trading.domain.Side;
import com.modernjava.trading.domain.Trade;
import com.modernjava.trading.quotes.AggregatedQuote;
import com.modernjava.trading.quotes.Quote;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Exercise 1: records. Read docs/01-records.md first.
 *
 * <p>Run with {@code ./mvnw -pl app test -Pexercises -Dgroups=e01}. When every test
 * passes, delete the two {@code @Tag} lines so the tests join the normal build.
 */
@Tag("exercise")
@Tag("e01")
@DisplayName("Exercise 1: records")
class E01RecordsTest {

    @ParameterizedTest(name = "{0} is a record")
    @ValueSource(classes = {Order.class, Trade.class, PriceLevel.class, Quote.class, AggregatedQuote.class})
    void valueTypesAreRecords(Class<?> type) {
        assertThat(type.isRecord()).as("%s should be a record", type.getSimpleName()).isTrue();
    }

    @Test
    void tradesThatDifferOnlyInTheSellOrderAreNotEqual() {
        Trade first = new Trade(1, "VOD.L", "B1", "S1", 100, 10);
        Trade second = new Trade(1, "VOD.L", "B1", "S2", 100, 10);

        assertThat(first).isNotEqualTo(second);
    }

    @Test
    void aggregatedQuotesWithTheSameDataAreEqual() {
        AggregatedQuote first = new AggregatedQuote("VOD.L", 101, "CHIX", 103, "TRQ", List.of("CHIX", "TRQ"));
        AggregatedQuote second = new AggregatedQuote("VOD.L", 101, "CHIX", 103, "TRQ", List.of("CHIX", "TRQ"));

        assertThat(first).isEqualTo(second).hasSameHashCodeAs(second);
    }

    @Test
    void aggregatedQuoteDoesNotChangeWhenTheCallerLaterChangesItsVenueList() {
        List<String> venues = new ArrayList<>(List.of("CHIX", "TRQ"));
        AggregatedQuote quote = new AggregatedQuote("VOD.L", 101, "CHIX", 103, "TRQ", venues);

        venues.add("LSE");

        assertThat(quote).isEqualTo(new AggregatedQuote("VOD.L", 101, "CHIX", 103, "TRQ", List.of("CHIX", "TRQ")));
    }

    @Test
    void orderRejectsABlankId() {
        assertThatThrownBy(() -> new Order(" ", "VOD.L", Side.BUY, 100, 10))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("orderId");
    }

    @Test
    void orderStillRejectsNulls() {
        assertThatThrownBy(() -> new Order("B1", null, Side.BUY, 100, 10))
                .isInstanceOf(NullPointerException.class);
    }
}
