package com.modernjava.trading.metrics;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class LatencyRecorderTest {

    @Test
    void emptyRecorderReportsZero() {
        LatencyRecorder recorder = new LatencyRecorder();

        assertThat(recorder.percentile(50)).isZero();
        assertThat(recorder.max()).isZero();
        assertThat(recorder.count()).isZero();
    }

    @Test
    void medianOfASmallSample() {
        LatencyRecorder recorder = new LatencyRecorder();
        for (long micros = 1; micros <= 9; micros++) {
            recorder.record(micros * 1_000);
        }

        assertThat(recorder.percentile(50)).isCloseTo(5_000, org.assertj.core.data.Percentage.withPercentage(1));
        assertThat(recorder.count()).isEqualTo(9);
    }

    @Test
    void rejectsNegativeLatencies() {
        assertThatThrownBy(() -> new LatencyRecorder().record(-1)).isInstanceOf(IllegalArgumentException.class);
    }
}
