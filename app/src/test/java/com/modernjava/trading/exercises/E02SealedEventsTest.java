package com.modernjava.trading.exercises;

import com.modernjava.trading.events.EventDescriber;
import com.modernjava.trading.events.OrderAccepted;
import com.modernjava.trading.events.OrderCancelled;
import com.modernjava.trading.events.OrderEvent;
import com.modernjava.trading.events.OrderExpired;
import com.modernjava.trading.events.OrderRejected;
import com.modernjava.trading.events.TradeExecuted;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Exercise 2: sealed types and pattern matching for switch. Read
 * docs/02-sealed-types-and-switch.md first.
 *
 * <p>Run with {@code ./mvnw -pl app test -Pexercises -Dgroups=e02}.
 */
@Tag("exercise")
@Tag("e02")
@DisplayName("Exercise 2: sealed types and switch")
class E02SealedEventsTest {

    @Test
    void orderEventIsSealed() {
        assertThat(OrderEvent.class.isSealed()).isTrue();
    }

    @Test
    void onlyTheKnownEventsArePermitted() {
        assertThat(OrderEvent.class.getPermittedSubclasses()).containsExactlyInAnyOrder(
                OrderAccepted.class, OrderRejected.class, TradeExecuted.class,
                OrderCancelled.class, OrderExpired.class);
    }

    @Test
    void describesExpiredOrders() {
        assertThat(new EventDescriber().describe(new OrderExpired("B1", 5)))
                .isEqualTo("EXPIRED B1 (5 left)");
    }
}
