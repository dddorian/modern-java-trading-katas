package com.modernjava.examples.records;

import java.util.List;
import java.util.Objects;

/**
 * A named basket of instrument symbols.
 *
 * <p>Shows the defensive copy a record needs when a component is mutable: without
 * {@code List.copyOf}, the caller could change the basket after creating it.
 */
public record Basket(String name, List<String> symbols) {

    public Basket {
        Objects.requireNonNull(name, "name");
        symbols = List.copyOf(symbols);   // copies, rejects nulls, and is unmodifiable
    }

    public int size() {
        return symbols.size();
    }
}
