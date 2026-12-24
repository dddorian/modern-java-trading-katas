package com.modernjava.examples.performance;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class PerformanceExamplesTest {

    @Test
    void primitiveArithmeticDoesNotAllocate() {
        long[] totals = new long[8];

        long bytes = AllocationMeter.bytesAllocatedBy(() -> {
            for (int i = 0; i < 100_000; i++) {
                totals[i & 7] += i;
            }
        });

        assertThat(bytes).isLessThan(1_024);
    }

    @Test
    void boxingIntoACollectionAllocatesEveryTime() {
        List<Long> boxed = new ArrayList<>(100_000);

        long bytes = AllocationMeter.bytesAllocatedBy(() -> {
            boxed.clear();
            for (long i = 0; i < 100_000; i++) {
                boxed.add(1_000 + i);   // outside the -128..127 cache: a new Long each time
            }
        });

        // 16 bytes per Long with compact headers, 24 without
        assertThat(bytes).isGreaterThanOrEqualTo(100_000L * 16);
    }

    @Test
    void smallBoxedValuesComeFromACache() {
        assertThat(Long.valueOf(100)).isSameAs(Long.valueOf(100));
        assertThat(Long.valueOf(1_000)).isNotSameAs(Long.valueOf(1_000));
    }

    @Test
    void nearestRankPercentiles() {
        long[] latencies = new long[100];
        for (int i = 0; i < 100; i++) {
            latencies[i] = i + 1;   // 1..100
        }

        assertThat(Percentiles.nearestRank(latencies, 50)).isEqualTo(50);
        assertThat(Percentiles.nearestRank(latencies, 99)).isEqualTo(99);
        assertThat(Percentiles.nearestRank(latencies, 99.9)).isEqualTo(100);
        assertThat(Percentiles.nearestRank(latencies, 100)).isEqualTo(100);
        assertThat(Percentiles.nearestRank(latencies, 0)).isEqualTo(1);
    }

    @Test
    void theMeanHidesTheTail() {
        long[] latencies = new long[1_000];
        java.util.Arrays.fill(latencies, 10);   // 10 µs normally...
        for (int i = 0; i < 10; i++) {
            latencies[i] = 5_000;               // ...and 1% of orders hit a 5 ms GC pause
        }

        double mean = java.util.Arrays.stream(latencies).average().orElseThrow();

        assertThat(mean).isLessThan(60);                                    // looks fine
        assertThat(Percentiles.nearestRank(latencies, 99)).isEqualTo(10);        // p99 looks fine too
        assertThat(Percentiles.nearestRank(latencies, 99.9)).isEqualTo(5_000);   // p99.9 shows the pause clients feel
    }
}
