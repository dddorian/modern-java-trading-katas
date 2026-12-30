package com.modernjava.trading.exercises;

import com.modernjava.trading.events.OrderCancelled;
import com.modernjava.trading.events.OrderEvent;
import com.modernjava.trading.events.OrderRejected;
import com.modernjava.trading.marketdata.EventBus;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Method;
import java.lang.reflect.ParameterizedType;
import java.lang.reflect.TypeVariable;
import java.lang.reflect.WildcardType;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.function.Consumer;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Exercise 10: type tokens, bounded type parameters and wildcards. Read
 * docs/10-wildcards-and-type-tokens.md first.
 *
 * <p>Run with {@code ./mvnw -pl app test -Pexercises -Dgroups=e10}.
 */
@Tag("exercise")
@Tag("e10")
@DisplayName("Exercise 10: type tokens and wildcards")
class E10TypeTokensAndWildcardsTest {

    @Test
    void aListenerForASupertypeReceivesEverySubtype() {
        EventBus bus = new EventBus();
        List<OrderEvent> everything = new ArrayList<>();
        List<OrderCancelled> cancels = new ArrayList<>();
        bus.subscribe(OrderEvent.class, everything::add);
        bus.subscribe(OrderCancelled.class, cancels::add);

        bus.publish(new OrderCancelled("B1", 5));
        bus.publish(new OrderRejected("B2", "duplicate order id"));

        assertThat(everything).containsExactly(new OrderCancelled("B1", 5), new OrderRejected("B2", "duplicate order id"));
        assertThat(cancels).containsExactly(new OrderCancelled("B1", 5));
    }

    private static Method subscribe() {
        return Arrays.stream(EventBus.class.getMethods())
                .filter(method -> method.getName().equals("subscribe"))
                .findFirst()
                .orElseThrow();
    }

    @Test
    void subscribeOnlyAcceptsOrderEventTypes() {
        TypeVariable<Method> e = subscribe().getTypeParameters()[0];

        assertThat(e.getBounds()).as("<E extends OrderEvent>").containsExactly(OrderEvent.class);
    }

    @Test
    void subscribeAcceptsAListenerForAnySupertypeOfE() {
        ParameterizedType listener = (ParameterizedType) subscribe().getGenericParameterTypes()[1];

        assertThat(listener.getRawType()).isEqualTo(Consumer.class);
        assertThat(listener.getActualTypeArguments()[0])
                .as("Consumer<? super E>")
                .isInstanceOfSatisfying(WildcardType.class,
                        wildcard -> assertThat(wildcard.getLowerBounds()).hasSize(1));
    }
}
