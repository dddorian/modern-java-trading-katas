package com.modernjava.trading.events;

import com.modernjava.trading.domain.Trade;

import java.util.Objects;

/** The incoming (aggressor) order traded against a resting order. */
public record TradeExecuted(String orderId, Trade trade) implements OrderEvent {

    public TradeExecuted {
        Objects.requireNonNull(orderId, "orderId");
        Objects.requireNonNull(trade, "trade");
    }
}
