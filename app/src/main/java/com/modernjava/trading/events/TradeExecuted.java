package com.modernjava.trading.events;

import com.modernjava.trading.domain.Trade;

import java.util.Objects;

/** The incoming (aggressor) order traded against a resting order. */
public final class TradeExecuted extends OrderEvent {

    private final Trade trade;

    public TradeExecuted(String aggressorOrderId, Trade trade) {
        super(aggressorOrderId);
        this.trade = Objects.requireNonNull(trade, "trade");
    }

    public Trade getTrade() {
        return trade;
    }

    @Override
    public boolean equals(Object o) {
        if (!(o instanceof TradeExecuted)) {
            return false;
        }
        TradeExecuted other = (TradeExecuted) o;
        return getOrderId().equals(other.getOrderId()) && trade.equals(other.trade);
    }

    @Override
    public int hashCode() {
        return Objects.hash(getOrderId(), trade);
    }

    @Override
    public String toString() {
        return "TradeExecuted{aggressor=" + getOrderId() + ", " + trade + "}";
    }
}
