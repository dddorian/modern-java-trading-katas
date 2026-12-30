package com.modernjava.trading.common;

import com.modernjava.trading.quotes.Quote;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class OutcomeTest {

    private static final Quote QUOTE = new Quote("LSE", "VOD.L", 100, 10, 104, 10);
    private static final Quote FALLBACK = new Quote("NONE", "VOD.L", 0, 0, 0, 0);

    @Test
    void successHoldsItsValue() {
        assertThat(Outcome.success(QUOTE).isSuccess()).isTrue();
        assertThat(Outcome.success(QUOTE).orElse(FALLBACK)).isEqualTo(QUOTE);
    }

    @Test
    void failureFallsBack() {
        assertThat(Outcome.failure("LSE is down").isSuccess()).isFalse();
        assertThat(Outcome.failure("LSE is down").orElse(FALLBACK)).isEqualTo(FALLBACK);
    }

    @Test
    void mapTransformsASuccess() {
        Quote widened = new Quote("LSE", "VOD.L", 99, 10, 105, 10);

        assertThat(Outcome.success(QUOTE).map(q -> widened)).isEqualTo(Outcome.success(widened));
    }
}
