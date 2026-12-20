package com.modernjava.trading.domain;

import java.util.Objects;

/** An execution between a buy order and a sell order. */
public final class Trade {

    private final long tradeId;
    private final String symbol;
    private final String buyOrderId;
    private final String sellOrderId;
    private final long priceTicks;
    private final long quantity;

    public Trade(long tradeId, String symbol, String buyOrderId, String sellOrderId,
                 long priceTicks, long quantity) {
        this.tradeId = tradeId;
        this.symbol = Objects.requireNonNull(symbol, "symbol");
        this.buyOrderId = Objects.requireNonNull(buyOrderId, "buyOrderId");
        this.sellOrderId = Objects.requireNonNull(sellOrderId, "sellOrderId");
        this.priceTicks = priceTicks;
        this.quantity = quantity;
    }

    public long getTradeId() {
        return tradeId;
    }

    public String getSymbol() {
        return symbol;
    }

    public String getBuyOrderId() {
        return buyOrderId;
    }

    public String getSellOrderId() {
        return sellOrderId;
    }

    public long getPriceTicks() {
        return priceTicks;
    }

    public long getQuantity() {
        return quantity;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (o == null || getClass() != o.getClass()) {
            return false;
        }
        Trade other = (Trade) o;
        return tradeId == other.tradeId
                && priceTicks == other.priceTicks
                && quantity == other.quantity
                && symbol.equals(other.symbol)
                && buyOrderId.equals(other.buyOrderId)
                && sellOrderId.equals(other.sellOrderId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(tradeId, symbol, buyOrderId, sellOrderId, priceTicks, quantity);
    }

    @Override
    public String toString() {
        return "Trade{tradeId=" + tradeId + ", symbol=" + symbol + ", buyOrderId=" + buyOrderId
                + ", sellOrderId=" + sellOrderId + ", priceTicks=" + priceTicks
                + ", quantity=" + quantity + "}";
    }
}
