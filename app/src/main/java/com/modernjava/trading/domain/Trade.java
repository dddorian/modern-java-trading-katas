package com.modernjava.trading.domain;

import java.util.Objects;

/**
 * An execution between a buy order and a sell order.
 */
public record Trade(long tradeId, String symbol, String buyOrderId, String sellOrderId, long priceTicks,
                    long quantity) {
    public Trade {
        Objects.requireNonNull(symbol, "symbol");
        Objects.requireNonNull(buyOrderId, "buyOrderId");
        Objects.requireNonNull(sellOrderId, "sellOrderId");
    }
}
