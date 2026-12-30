package com.modernjava.trading.marketdata;

import java.util.HashMap;
import java.util.Map;

/**
 * The latest value seen for each key.
 *
 * <p>Written pre-generics style with raw types: it holds any key and any value, and
 * every caller casts on the way out, hoping the value is the type it expects.
 */
@SuppressWarnings({"rawtypes", "unchecked"})
public final class LastValueCache {

    private final Map values = new HashMap();

    public void put(Object key, Object value) {
        values.put(key, value);
    }

    /** The latest value for {@code key}, or {@code null} if there is none. */
    public Object get(Object key) {
        return values.get(key);
    }

    public int size() {
        return values.size();
    }
}
