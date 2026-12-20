package com.modernjava.trading.events;

import com.modernjava.trading.domain.Order;
import com.modernjava.trading.domain.Side;
import com.modernjava.trading.domain.Trade;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class EventDescriberTest {

    private final EventDescriber describer = new EventDescriber();

    @Test
    void describesAcceptedOrders() {
        OrderEvent event = new OrderAccepted(new Order("B1", "VOD.L", Side.BUY, 100, 10));

        assertThat(describer.describe(event)).isEqualTo("ACCEPTED B1 BUY 10 VOD.L @ 100");
    }

    @Test
    void describesRejectedOrders() {
        assertThat(describer.describe(new OrderRejected("B1", "price must be positive")))
                .isEqualTo("REJECTED B1: price must be positive");
    }

    @Test
    void describesTrades() {
        OrderEvent event = new TradeExecuted("B1", new Trade(7, "VOD.L", "B1", "S1", 100, 5));

        assertThat(describer.describe(event)).isEqualTo("TRADE #7 5 VOD.L @ 100 (buy B1, sell S1)");
    }

    @Test
    void describesCancellations() {
        assertThat(describer.describe(new OrderCancelled("B1", 3))).isEqualTo("CANCELLED B1 (3 left)");
    }
}
