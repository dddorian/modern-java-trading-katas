package com.modernjava.trading.marketdata;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.function.BinaryOperator;

/**
 * The latest value seen for each key. The type parameters let the compiler check
 * every put and get, so callers never cast.
 *
 * @param <K> the key type, such as a symbol
 * @param <V> the value type
 */
public final class LastValueCache<K, V> {

    private final Map<K, V> values = new HashMap<>();

    public void put(K key, V value) {
        values.put(key, value);
    }

    public Optional<V> get(K key) {
        return Optional.ofNullable(values.get(key));
    }

    /** Combines {@code value} with the current value, or stores it if there is none. */
    public V merge(K key, V value, BinaryOperator<V> combiner) {
        return values.merge(key, value, combiner);
    }

    public int size() {
        return values.size();
    }
}
