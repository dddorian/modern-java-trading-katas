package com.modernjava.examples.performance;

import java.util.Arrays;

/** Nearest-rank percentiles over an exact sample, for comparison with a histogram. */
public final class Percentiles {

    private Percentiles() {
    }

    /**
     * The smallest value such that at least {@code percentile}% of samples are at or below
     * it. Rank = ceil(p / 100 * n), counted from 1.
     */
    public static long nearestRank(long[] samples, double percentile) {
        if (samples.length == 0) {
            throw new IllegalArgumentException("no samples");
        }
        long[] sorted = samples.clone();
        Arrays.sort(sorted);
        int rank = (int) Math.max(1, Math.ceil(percentile / 100 * sorted.length));
        return sorted[rank - 1];
    }
}
