package com.modernjava.trading.events;

import com.modernjava.trading.domain.Trade;

import java.util.List;

/** Adds up a list of events into an {@link ActivitySummary}. */
public final class ActivitySummariser {

    public ActivitySummary summarise(List<OrderEvent> events) {
        return events.stream()
                .map(ActivitySummariser::contribution)
                .reduce(ActivitySummary.EMPTY, ActivitySummary::plus);
    }

    private static ActivitySummary contribution(OrderEvent event) {
        return switch (event) {
            case OrderAccepted _ -> new ActivitySummary(1, 0, 0, 0, 0);
            case OrderRejected _ -> new ActivitySummary(0, 1, 0, 0, 0);
            case TradeExecuted(_, Trade(_, _, _, _, long price, long quantity)) ->
                    new ActivitySummary(0, 0, quantity, price * quantity, 0);
            case OrderCancelled(_, long quantity) -> new ActivitySummary(0, 0, 0, 0, quantity);
            case OrderExpired(_, long quantity) -> new ActivitySummary(0, 0, 0, 0, quantity);
        };
    }
}
