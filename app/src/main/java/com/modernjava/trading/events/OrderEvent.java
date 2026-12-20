package com.modernjava.trading.events;

/**
 * Everything the order book reports. Sealed, so a switch over the events is checked
 * for completeness by the compiler.
 */
public sealed interface OrderEvent
        permits OrderAccepted, OrderRejected, TradeExecuted, OrderCancelled, OrderExpired {

    String orderId();
}
