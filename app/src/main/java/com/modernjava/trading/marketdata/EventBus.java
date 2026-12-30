package com.modernjava.trading.marketdata;

import com.modernjava.trading.events.OrderEvent;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/**
 * Delivers order events to listeners that subscribed by event type, for example the
 * blotter, the risk engine and the audit log.
 */
public final class EventBus {

    private final Map<Class<?>, List<Consumer<Object>>> listeners = new HashMap<>();

    @SuppressWarnings("unchecked")
    public <E> void subscribe(Class<E> type, Consumer<E> listener) {
        listeners.computeIfAbsent(type, key -> new ArrayList<>()).add((Consumer<Object>) listener);
    }

    public void publish(OrderEvent event) {
        for (Consumer<Object> listener : listeners.getOrDefault(event.getClass(), List.of())) {
            listener.accept(event);
        }
    }
}
