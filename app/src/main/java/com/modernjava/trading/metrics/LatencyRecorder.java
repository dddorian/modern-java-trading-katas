package com.modernjava.trading.metrics;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Records order round-trip latencies in nanoseconds and reports percentiles for the
 * monitoring dashboard. {@link #record} is called on the order path.
 *
 * <p>Java 11 style: stores every sample, boxed, and sorts a copy for each percentile.
 */
public final class LatencyRecorder {

    private final List<Long> samples = new ArrayList<>();

    public void record(long nanos) {
        if (nanos < 0) {
            throw new IllegalArgumentException("latency must not be negative: " + nanos);
        }
        samples.add(nanos);
    }

    /**
     * The latency at or below which {@code percentile} percent of samples fall, for
     * example 99.0 for p99. Accurate to within 1%.
     */
    public long percentile(double percentile) {
        if (samples.isEmpty()) {
            return 0;
        }
        List<Long> sorted = new ArrayList<>(samples);
        Collections.sort(sorted);
        int index = (int) (percentile / 100 * sorted.size());
        return sorted.get(index);
    }

    public long max() {
        return samples.isEmpty() ? 0 : Collections.max(samples);
    }

    public long count() {
        return samples.size();
    }
}
