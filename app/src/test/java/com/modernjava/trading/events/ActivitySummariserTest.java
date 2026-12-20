package com.modernjava.trading.events;

import com.modernjava.trading.domain.Order;
import com.modernjava.trading.domain.Side;
import com.modernjava.trading.domain.Trade;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class ActivitySummariserTest {

    private final ActivitySummariser summariser = new ActivitySummariser();

    @Test
    void addsUpAcceptedRejectedAndTraded() {
        List<OrderEvent> events = List.of(
                new OrderAccepted(new Order("B1", "VOD.L", Side.BUY, 100, 10)),
                new OrderRejected("B2", "price must be positive"),
                new TradeExecuted("B1", new Trade(1, "VOD.L", "B1", "S1", 100, 4)),
                new TradeExecuted("B1", new Trade(2, "VOD.L", "B1", "S2", 101, 6)));

        assertThat(summariser.summarise(events)).isEqualTo(new ActivitySummary(1, 1, 10, 1006, 0));
    }

    @Test
    void emptyListGivesZeroes() {
        assertThat(summariser.summarise(List.of())).isEqualTo(new ActivitySummary(0, 0, 0, 0, 0));
    }
}
