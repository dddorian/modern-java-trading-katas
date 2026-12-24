package com.modernjava.trading.marketdata;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class VwapCalculatorTest {

    private final VwapCalculator vwap = new VwapCalculator();

    @Test
    void noTradesGivesNaN() {
        assertThat(vwap.vwap()).isNaN();
        assertThat(vwap.volume()).isZero();
    }

    @Test
    void weightsPricesByQuantity() {
        vwap.onTrade(100, 30);
        vwap.onTrade(110, 10);

        assertThat(vwap.vwap()).isEqualTo(102.0);
        assertThat(vwap.volume()).isEqualTo(40);
    }

    @Test
    void resetStartsAgain() {
        vwap.onTrade(100, 30);
        vwap.reset();
        vwap.onTrade(200, 1);

        assertThat(vwap.vwap()).isEqualTo(200.0);
    }
}
