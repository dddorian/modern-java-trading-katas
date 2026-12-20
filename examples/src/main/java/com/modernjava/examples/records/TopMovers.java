package com.modernjava.examples.records;

import java.util.Comparator;
import java.util.List;
import java.util.Map;

/**
 * Shows a local record: a throwaway type declared inside a method to give names
 * to an intermediate result instead of using a Map.Entry or an Object[].
 */
public final class TopMovers {

    private TopMovers() {
    }

    /** Symbols ordered by absolute percentage move, largest first. */
    public static List<String> byAbsoluteMove(Map<String, Double> percentMoves, int limit) {
        record Move(String symbol, double absPercent) {
        }
        return percentMoves.entrySet().stream()
                .map(e -> new Move(e.getKey(), Math.abs(e.getValue())))
                .sorted(Comparator.comparingDouble(Move::absPercent).reversed().thenComparing(Move::symbol))
                .limit(limit)
                .map(Move::symbol)
                .toList();
    }
}
