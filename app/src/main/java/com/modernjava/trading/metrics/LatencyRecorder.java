package com.modernjava.trading.metrics;

/**
 * Records order round-trip latencies in nanoseconds and reports percentiles for the
 * monitoring dashboard. {@link #record} is called on the order path.
 *
 * <p>A log-linear histogram, the idea behind HdrHistogram: values are grouped by their
 * highest set bit, and each group is split into {@value #SUB_BUCKETS} linear sub-buckets,
 * so every bucket is narrower than 1/128 (0.8%) of the values it holds. Memory is fixed
 * at 64 KB whatever the number of samples, and {@code record} never allocates.
 * Not thread-safe: use one per thread and merge, or guard externally.
 */
public final class LatencyRecorder {

    private static final int SUB_BUCKET_BITS = 7;
    private static final int SUB_BUCKETS = 1 << SUB_BUCKET_BITS;

    private final long[] counts = new long[64 * SUB_BUCKETS];
    private long count;
    private long max;

    public void record(long nanos) {
        if (nanos < 0) {
            throw new IllegalArgumentException("latency must not be negative: " + nanos);
        }
        counts[indexOf(nanos)]++;
        count++;
        max = Math.max(max, nanos);
    }

    /**
     * The latency at or below which {@code percentile} percent of samples fall, for
     * example 99.0 for p99, using the nearest-rank method. Accurate to within 1%.
     */
    public long percentile(double percentile) {
        if (count == 0) {
            return 0;
        }
        long rank = Math.max(1, (long) Math.ceil(percentile / 100 * count));
        long seen = 0;
        for (int index = 0; index < counts.length; index++) {
            seen += counts[index];
            if (seen >= rank) {
                return Math.min(highestValueIn(index), max);
            }
        }
        return max;
    }

    public long max() {
        return max;
    }

    public long count() {
        return count;
    }

    /** Values below 128 get a bucket each; above that, 128 sub-buckets per power of two. */
    static int indexOf(long value) {
        if (value < SUB_BUCKETS) {
            return (int) value;
        }
        int highestBit = 63 - Long.numberOfLeadingZeros(value);          // 7..62
        int shift = highestBit - SUB_BUCKET_BITS;
        int subBucket = (int) (value >>> shift) & (SUB_BUCKETS - 1);     // the 7 bits after the highest
        return (shift + 1) * SUB_BUCKETS + subBucket;
    }

    static long highestValueIn(int index) {
        if (index < SUB_BUCKETS) {
            return index;
        }
        int shift = index / SUB_BUCKETS - 1;
        long subBucket = index % SUB_BUCKETS;
        long lowest = (SUB_BUCKETS + subBucket) << shift;
        return lowest + (1L << shift) - 1;
    }
}
