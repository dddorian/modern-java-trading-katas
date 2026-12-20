package com.modernjava.examples.sequenced;

import java.util.ArrayDeque;
import java.util.Collections;
import java.util.Deque;
import java.util.List;
import java.util.Optional;
import java.util.SequencedCollection;

/**
 * The last N prices for a symbol, using the SequencedCollection methods on a Deque:
 * addLast, removeFirst, getFirst, getLast and reversed.
 */
public final class PriceHistory {

    private final int capacity;
    private final Deque<Long> prices = new ArrayDeque<>();

    public PriceHistory(int capacity) {
        this.capacity = capacity;
    }

    public void record(long priceTicks) {
        prices.addLast(priceTicks);
        if (prices.size() > capacity) {
            prices.removeFirst();
        }
    }

    public Optional<Long> latest() {
        return prices.isEmpty() ? Optional.empty() : Optional.of(prices.getLast());
    }

    /** Read-only, newest first, and live: it reflects later calls to {@link #record}. */
    public SequencedCollection<Long> newestFirst() {
        return Collections.unmodifiableSequencedCollection(prices.reversed());
    }

    /** A snapshot copy, oldest first. */
    public List<Long> snapshot() {
        return List.copyOf(prices);
    }
}
