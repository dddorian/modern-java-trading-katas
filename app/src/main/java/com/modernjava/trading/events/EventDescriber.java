package com.modernjava.trading.events;

import com.modernjava.trading.domain.Order;
import com.modernjava.trading.domain.Trade;

/**
 * Turns events into one-line messages for the blotter.
 *
 * <p>Java 11 style: an instanceof chain with casts and a runtime fallback, so a
 * missing branch is only found when that event shows up in production.
 */
public final class EventDescriber {

    public String describe(OrderEvent event) {
        if (event instanceof OrderAccepted) {
            Order order = ((OrderAccepted) event).getOrder();
            return "ACCEPTED " + order.getOrderId() + " " + order.getSide() + " "
                    + order.getQuantity() + " " + order.getSymbol() + " @ " + order.getPriceTicks();
        } else if (event instanceof OrderRejected) {
            OrderRejected rejected = (OrderRejected) event;
            return "REJECTED " + rejected.getOrderId() + ": " + rejected.getReason();
        } else if (event instanceof TradeExecuted) {
            Trade trade = ((TradeExecuted) event).getTrade();
            return "TRADE #" + trade.getTradeId() + " " + trade.getQuantity() + " " + trade.getSymbol()
                    + " @ " + trade.getPriceTicks() + " (buy " + trade.getBuyOrderId()
                    + ", sell " + trade.getSellOrderId() + ")";
        } else if (event instanceof OrderCancelled) {
            OrderCancelled cancelled = (OrderCancelled) event;
            return "CANCELLED " + cancelled.getOrderId() + " (" + cancelled.getCancelledQuantity() + " left)";
        }
        throw new IllegalArgumentException("Unknown event type: " + event.getClass().getName());
    }
}
