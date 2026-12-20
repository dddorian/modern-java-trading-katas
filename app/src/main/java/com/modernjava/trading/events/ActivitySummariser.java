package com.modernjava.trading.events;

import com.modernjava.trading.domain.Trade;

import java.util.List;

/** Adds up a list of events into an {@link ActivitySummary}. */
public final class ActivitySummariser {

    public ActivitySummary summarise(List<OrderEvent> events) {
        int accepted = 0;
        int rejected = 0;
        long tradedQuantity = 0;
        long tradedNotional = 0;
        long removedQuantity = 0;

        for (OrderEvent event : events) {
            if (event instanceof OrderAccepted) {
                accepted++;
            } else if (event instanceof OrderRejected) {
                rejected++;
            } else if (event instanceof TradeExecuted) {
                Trade trade = ((TradeExecuted) event).getTrade();
                tradedQuantity += trade.getQuantity();
                tradedNotional += trade.getPriceTicks() * trade.getQuantity();
            } else if (event instanceof OrderCancelled) {
                OrderCancelled cancelled = (OrderCancelled) event;
                removedQuantity += cancelled.getCancelledQuantity();
            } else if (event instanceof OrderExpired) {
                OrderCancelled expired = (OrderCancelled) event;
                removedQuantity += expired.getCancelledQuantity();
            }
        }
        return new ActivitySummary(accepted, rejected, tradedQuantity, tradedNotional, removedQuantity);
    }
}
