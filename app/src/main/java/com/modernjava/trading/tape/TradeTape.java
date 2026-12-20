package com.modernjava.trading.tape;

import com.modernjava.trading.domain.Trade;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

/**
 * The most recent trades, oldest first, up to a fixed capacity. Feeds the
 * "time and sales" panel on the trading screen.
 *
 * <p>Uses the {@link java.util.SequencedCollection} methods, so each end of the
 * list is named rather than computed from an index.
 */
public final class TradeTape {

    private final int capacity;
    private final List<Trade> trades = new ArrayList<>();
    private final List<Trade> oldestFirst = Collections.unmodifiableList(trades);
    private final List<Trade> newestFirst = Collections.unmodifiableList(trades.reversed());

    public TradeTape(int capacity) {
        if (capacity <= 0) {
            throw new IllegalArgumentException("capacity must be positive");
        }
        this.capacity = capacity;
    }

    public void add(Trade trade) {
        trades.addLast(trade);
        if (trades.size() > capacity) {
            trades.removeFirst();
        }
    }

    public Optional<Trade> latest() {
        return trades.isEmpty() ? Optional.empty() : Optional.of(trades.getLast());
    }

    public Optional<Trade> oldest() {
        return trades.isEmpty() ? Optional.empty() : Optional.of(trades.getFirst());
    }

    /** Trades oldest first: a read-only live view. */
    public List<Trade> oldestFirst() {
        return oldestFirst;
    }

    /** Trades newest first, as shown on screen: a read-only live view. */
    public List<Trade> newestFirst() {
        return newestFirst;
    }

    public int size() {
        return trades.size();
    }
}
