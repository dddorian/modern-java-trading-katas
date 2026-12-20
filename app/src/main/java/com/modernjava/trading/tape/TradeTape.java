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
 * <p>Java 11 style: index arithmetic on an ArrayList, and copies made to show the
 * trades newest first.
 */
public final class TradeTape {

    private final int capacity;
    private final List<Trade> trades = new ArrayList<>();

    public TradeTape(int capacity) {
        if (capacity <= 0) {
            throw new IllegalArgumentException("capacity must be positive");
        }
        this.capacity = capacity;
    }

    public void add(Trade trade) {
        trades.add(trade);
        if (trades.size() > capacity) {
            trades.remove(trades.size() - 1);
        }
    }

    public Optional<Trade> latest() {
        return trades.isEmpty() ? Optional.empty() : Optional.of(trades.get(trades.size() - 1));
    }

    public Optional<Trade> oldest() {
        return trades.isEmpty() ? Optional.empty() : Optional.of(trades.get(0));
    }

    /** Trades oldest first. */
    public List<Trade> oldestFirst() {
        return Collections.unmodifiableList(trades);
    }

    /** Trades newest first, as shown on screen. */
    public List<Trade> newestFirst() {
        List<Trade> copy = new ArrayList<>(trades);
        Collections.reverse(copy);
        return Collections.unmodifiableList(copy);
    }

    public int size() {
        return trades.size();
    }
}
