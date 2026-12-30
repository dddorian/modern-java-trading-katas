package com.modernjava.trading.marketdata;

import com.modernjava.trading.events.OrderCancelled;
import com.modernjava.trading.events.OrderRejected;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class EventBusTest {

    @Test
    void deliversEventsToListenersOfTheirExactType() {
        EventBus bus = new EventBus();
        List<OrderCancelled> cancels = new ArrayList<>();
        bus.subscribe(OrderCancelled.class, cancels::add);

        bus.publish(new OrderCancelled("B1", 5));
        bus.publish(new OrderRejected("B2", "duplicate order id"));

        assertThat(cancels).containsExactly(new OrderCancelled("B1", 5));
    }
}
