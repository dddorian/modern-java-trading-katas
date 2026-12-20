package com.modernjava.trading.events;

/**
 * Turns events into one-line messages for the blotter. The switch has no default
 * branch: adding a new event type is a compile error here until it is handled.
 */
public final class EventDescriber {

    public String describe(OrderEvent event) {
        return switch (event) {
            case OrderAccepted accepted -> {
                var order = accepted.order();
                yield "ACCEPTED " + order.orderId() + " " + order.side() + " "
                        + order.quantity() + " " + order.symbol() + " @ " + order.priceTicks();
            }
            case OrderRejected rejected -> "REJECTED " + rejected.orderId() + ": " + rejected.reason();
            case TradeExecuted executed -> {
                var trade = executed.trade();
                yield "TRADE #" + trade.tradeId() + " " + trade.quantity() + " " + trade.symbol()
                        + " @ " + trade.priceTicks() + " (buy " + trade.buyOrderId()
                        + ", sell " + trade.sellOrderId() + ")";
            }
            case OrderCancelled cancelled ->
                    "CANCELLED " + cancelled.orderId() + " (" + cancelled.cancelledQuantity() + " left)";
            case OrderExpired expired ->
                    "EXPIRED " + expired.orderId() + " (" + expired.expiredQuantity() + " left)";
        };
    }
}
