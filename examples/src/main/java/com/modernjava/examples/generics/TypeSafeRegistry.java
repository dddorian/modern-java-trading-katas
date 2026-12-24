package com.modernjava.examples.generics;

import java.util.HashMap;
import java.util.Map;

/**
 * A heterogeneous container: one map holding values of different types, kept type-safe
 * by using each value's {@code Class<T>} as its key (a "type token").
 */
public final class TypeSafeRegistry {

    private final Map<Class<?>, Object> services = new HashMap<>();

    public <T> void register(Class<T> type, T service) {
        services.put(type, type.cast(service));   // cast checks at runtime too, even through raw callers
    }

    public <T> T lookup(Class<T> type) {
        Object service = services.get(type);
        if (service == null) {
            throw new IllegalArgumentException("nothing registered for " + type.getSimpleName());
        }
        return type.cast(service);                // checked cast: no @SuppressWarnings needed
    }
}
