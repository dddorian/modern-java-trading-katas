package com.modernjava.trading.exercises;

import com.modernjava.trading.metrics.LatencyRecorder;
import org.assertj.core.data.Percentage;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Exercise 13: a fixed-size latency histogram. Read docs/12-measuring-performance.md first.
 *
 * <p>Run with {@code ./mvnw -pl app test -Pexercises -Dgroups=e13}.
 */
@Tag("exercise")
@Tag("e13")
@DisplayName("Exercise 13: latency histogram")
class E13LatencyHistogramTest {

    private static final Percentage ONE_PERCENT = Percentage.withPercentage(1);

    private static LatencyRecorder oneToTenThousandMicros() {
        LatencyRecorder recorder = new LatencyRecorder();
        for (long micros = 1; micros <= 10_000; micros++) {
            recorder.record(micros * 1_000);
        }
        return recorder;
    }

    @Test
    void percentilesUseTheNearestRankAndAreAccurateToOnePercent() {
        LatencyRecorder recorder = oneToTenThousandMicros();

        assertThat(recorder.percentile(50)).isCloseTo(5_000_000, ONE_PERCENT);
        assertThat(recorder.percentile(99)).isCloseTo(9_900_000, ONE_PERCENT);
        assertThat(recorder.percentile(99.9)).isCloseTo(9_990_000, ONE_PERCENT);
    }

    @Test
    void p100IsTheMaximum() {
        LatencyRecorder recorder = oneToTenThousandMicros();

        assertThat(recorder.percentile(100)).isCloseTo(10_000_000, ONE_PERCENT);
        assertThat(recorder.max()).isEqualTo(10_000_000);
    }

    @Test
    void recordDoesNotAllocate() {
        LatencyRecorder recorder = new LatencyRecorder();

        long bytes = AllocationMeter.bytesAllocatedBy(() -> {
            for (int i = 0; i < 100_000; i++) {
                recorder.record(50_000 + i * 7L);
            }
        });

        assertThat(bytes).as("bytes allocated by 100,000 calls to record").isLessThan(1_024);
    }

    @Test
    void memoryDoesNotGrowWithTheNumberOfSamples() {
        LatencyRecorder recorder = new LatencyRecorder();

        long bytes = AllocationMeter.bytesAllocatedBy(() -> {
            for (int i = 0; i < 1_000_000; i++) {
                recorder.record(1_000 + i);
            }
        });

        assertThat(bytes).isLessThan(1_024);
        assertThat(recorder.count()).isEqualTo(2_000_000);
    }
}
