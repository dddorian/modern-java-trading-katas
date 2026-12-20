package com.modernjava.trading.exercises;

import com.modernjava.trading.domain.Order;
import com.modernjava.trading.domain.Side;
import com.modernjava.trading.domain.Trade;
import com.modernjava.trading.events.ActivitySummariser;
import com.modernjava.trading.events.ActivitySummary;
import com.modernjava.trading.events.OrderAccepted;
import com.modernjava.trading.events.OrderCancelled;
import com.modernjava.trading.events.OrderEvent;
import com.modernjava.trading.events.OrderExpired;
import com.modernjava.trading.events.OrderRejected;
import com.modernjava.trading.events.TradeExecuted;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Exercise 3: record patterns and unnamed variables. Read docs/03-record-patterns.md first.
 * Do exercises 1 and 2 before this one.
 *
 * <p>Run with {@code ./mvnw -pl app test -Pexercises -Dgroups=e03}.
 */
@Tag("exercise")
@Tag("e03")
@DisplayName("Exercise 3: record patterns")
class E03RecordPatternsTest {

    private final ActivitySummariser summariser = new ActivitySummariser();

    @Test
    void countsCancelledAndExpiredQuantityAsRemoved() {
        List<OrderEvent> events = List.of(
                new OrderAccepted(new Order("B1", "VOD.L", Side.BUY, 100, 10)),
                new OrderAccepted(new Order("B2", "VOD.L", Side.BUY, 99, 8)),
                new TradeExecuted("S1", new Trade(1, "VOD.L", "B1", "S1", 100, 4)),
                new OrderCancelled("B1", 6),
                new OrderRejected("B3", "duplicate order id"),
                new OrderExpired("B2", 8));

        assertThat(summariser.summarise(events)).isEqualTo(new ActivitySummary(2, 1, 4, 400, 14));
    }

    @Test
    void activitySummaryIsARecord() {
        assertThat(ActivitySummary.class.isRecord()).isTrue();
    }
}
