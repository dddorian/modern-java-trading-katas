package com.modernjava.trading.exercises;

import com.modernjava.trading.marketdata.VwapCalculator;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;

/**
 * Exercise 12: an allocation-free hot path. Read docs/13-memory-and-gc.md first.
 *
 * <p>Run with {@code ./mvnw -pl app test -Pexercises -Dgroups=e12}.
 */
@Tag("exercise")
@Tag("e12")
@DisplayName("Exercise 12: allocation-free VWAP")
class E12AllocationFreeTest {

    @Test
    void vwapKeepsItsFraction() {
        VwapCalculator vwap = new VwapCalculator();
        vwap.onTrade(100, 1);
        vwap.onTrade(101, 1);

        assertThat(vwap.vwap()).isEqualTo(100.5);
    }

    @Test
    void onTradeDoesNotAllocate() {
        VwapCalculator vwap = new VwapCalculator();

        long bytes = AllocationMeter.bytesAllocatedBy(() -> {
            for (int i = 0; i < 100_000; i++) {
                vwap.onTrade(10_000 + (i % 100), 1 + (i % 10));
            }
        });

        assertThat(bytes).as("bytes allocated by 100,000 calls to onTrade").isLessThan(1_024);
    }

    @Test
    void readingTheVwapTakesConstantTimeWhateverTheHistory() {
        VwapCalculator vwap = new VwapCalculator();
        for (int i = 0; i < 1_000_000; i++) {
            vwap.onTrade(10_000 + (i % 100), 1);
        }

        // 2,000 reads over a million trades: milliseconds if each read is O(1), seconds if it walks every trade
        assertTimeoutPreemptively(Duration.ofMillis(500), () -> {
            for (int i = 0; i < 1_000; i++) {
                vwap.vwap();
                vwap.volume();
            }
        });
        assertThat(vwap.volume()).isEqualTo(1_000_000);
    }
}
