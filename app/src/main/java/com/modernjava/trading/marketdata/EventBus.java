package com.modernjava.trading.marketdata;

import com.modernjava.trading.events.OrderEvent;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;

/**
 * Delivers order events to listeners that subscribed by event type, for example the
 * blotter, the risk engine and the audit log. A listener for a type also receives
 * every subtype, so subscribing to {@code OrderEvent.class} receives everything.
 */
public final class EventBus {

    /** Keeps the type token and the listener together, so delivery needs no unchecked cast. */
    private record Subscription<E extends OrderEvent>(Class<E> type, Consumer<? super E> listener) {
        void deliver(OrderEvent event) {
            if (type.isInstance(event)) {
                listener.accept(type.cast(event));
            }
        }
    }

    private final List<Subscription<?>> subscriptions = new CopyOnWriteArrayList<>();

    /**
     * @param type     the event type to receive, including its subtypes
     * @param listener any consumer that can accept an {@code E}: a {@code Consumer<E>},
     *                 a {@code Consumer<OrderEvent>} or a {@code Consumer<Object>}
     */
    public <E extends OrderEvent> void subscribe(Class<E> type, Consumer<? super E> listener) {
        subscriptions.add(new Subscription<>(type, listener));
    }

    public void publish(OrderEvent event) {
        for (Subscription<?> subscription : subscriptions) {
            subscription.deliver(event);
        }
    }
}
