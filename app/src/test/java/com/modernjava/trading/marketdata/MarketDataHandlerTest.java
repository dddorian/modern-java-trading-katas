package com.modernjava.trading.marketdata;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class MarketDataHandlerTest {

    private final MarketDataHandler handler = new MarketDataHandler();

    @Test
    void keepsTheLatestMidPerSymbol() {
        handler.onQuote("VOD.L", 100, 104);
        handler.onQuote("VOD.L", 101, 105);
        handler.onQuote("BARC.L", 200, 202);

        assertThat(handler.midTicks("VOD.L")).isEqualTo(103L);
        assertThat(handler.midTicks("BARC.L")).isEqualTo(201L);
        assertThat(handler.midTicks("LLOY.L")).isNull();
    }

    @Test
    void anUntradedSymbolHasZeroTrades() {
        assertThat(handler.tradeCount("VOD.L")).isZero();
    }
}
