package com.modernjava.trading.book;

import com.modernjava.trading.domain.Order;
import com.modernjava.trading.domain.Side;
import com.modernjava.trading.domain.Trade;
import com.modernjava.trading.events.OrderAccepted;
import com.modernjava.trading.events.OrderCancelled;
import com.modernjava.trading.events.OrderEvent;
import com.modernjava.trading.events.OrderExpired;
import com.modernjava.trading.events.OrderRejected;
import com.modernjava.trading.events.TradeExecuted;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.NavigableMap;
import java.util.TreeMap;

/**
 * A price-time priority limit order book for a single instrument.
 *
 * <p>Not thread-safe: like most matching engines it is meant to be driven by a
 * single thread, with orders handed to it through a queue.
 */
public final class OrderBook {

    private final String symbol;
    private final NavigableMap<Long, Deque<RestingOrder>> bids = new TreeMap<>(Collections.reverseOrder());
    private final NavigableMap<Long, Deque<RestingOrder>> asks = new TreeMap<>();
    private final Map<String, RestingOrder> ordersById = new HashMap<>();
    private long nextTradeId = 1;

    public OrderBook(String symbol) {
        this.symbol = symbol;
    }

    public String getSymbol() {
        return symbol;
    }

    /**
     * Validates the order, matches it against the opposite side and rests any remainder.
     *
     * @return the events in the order they happened: accepted first, then any trades;
     *         or a single rejection
     */
    public List<OrderEvent> submit(Order order) {
        String rejection = validate(order);
        if (rejection != null) {
            return Collections.singletonList(new OrderRejected(order.getOrderId(), rejection));
        }

        List<OrderEvent> events = new ArrayList<>();
        events.add(new OrderAccepted(order));

        long remaining = match(order, events);
        if (remaining > 0) {
            RestingOrder resting = new RestingOrder(order, remaining);
            sideOf(order.getSide())
                    .computeIfAbsent(order.getPriceTicks(), price -> new ArrayDeque<>())
                    .addLast(resting);
            ordersById.put(order.getOrderId(), resting);
        }
        return events;
    }

    /** Removes a resting order. Unknown or already filled orders are rejected. */
    public OrderEvent cancel(String orderId) {
        RestingOrder resting = ordersById.remove(orderId);
        if (resting == null) {
            return new OrderRejected(orderId, "unknown order");
        }
        NavigableMap<Long, Deque<RestingOrder>> side = sideOf(resting.order.getSide());
        Deque<RestingOrder> level = side.get(resting.order.getPriceTicks());
        level.remove(resting);
        if (level.isEmpty()) {
            side.remove(resting.order.getPriceTicks());
        }
        return new OrderCancelled(orderId, resting.remaining);
    }

    /**
     * Expires every resting order at the end of the trading day, bids first, each side
     * in price-time priority. The book is empty afterwards.
     */
    public List<OrderEvent> endOfDay() {
        List<OrderEvent> events = new ArrayList<>();
        for (NavigableMap<Long, Deque<RestingOrder>> side : List.of(bids, asks)) {
            for (Deque<RestingOrder> level : side.values()) {
                for (RestingOrder resting : level) {
                    events.add(new OrderExpired(resting.order.getOrderId(), resting.remaining));
                }
            }
            side.clear();
        }
        ordersById.clear();
        return events;
    }

    /** Best (highest) bid price, or {@code null} if there are no bids. */
    public Long bestBid() {
        return bids.isEmpty() ? null : bids.firstKey();
    }

    /** Best (lowest) ask price, or {@code null} if there are no asks. */
    public Long bestAsk() {
        return asks.isEmpty() ? null : asks.firstKey();
    }

    /** Price levels for one side, best price first. */
    public List<PriceLevel> depth(Side side) {
        List<PriceLevel> levels = new ArrayList<>();
        for (Map.Entry<Long, Deque<RestingOrder>> entry : sideOf(side).entrySet()) {
            long total = 0;
            for (RestingOrder resting : entry.getValue()) {
                total += resting.remaining;
            }
            levels.add(new PriceLevel(entry.getKey(), total, entry.getValue().size()));
        }
        return levels;
    }

    private String validate(Order order) {
        if (!symbol.equals(order.getSymbol())) {
            return "wrong symbol: " + order.getSymbol();
        }
        if (order.getQuantity() <= 0) {
            return "quantity must be positive";
        }
        if (order.getPriceTicks() <= 0) {
            return "price must be positive";
        }
        if (ordersById.containsKey(order.getOrderId())) {
            return "duplicate order id";
        }
        return null;
    }

    private long match(Order incoming, List<OrderEvent> events) {
        NavigableMap<Long, Deque<RestingOrder>> opposite = sideOf(incoming.getSide().opposite());
        long remaining = incoming.getQuantity();

        Iterator<Map.Entry<Long, Deque<RestingOrder>>> levels = opposite.entrySet().iterator();
        while (remaining > 0 && levels.hasNext()) {
            Map.Entry<Long, Deque<RestingOrder>> level = levels.next();
            long levelPrice = level.getKey();
            if (!crosses(incoming, levelPrice)) {
                break;
            }
            Deque<RestingOrder> queue = level.getValue();
            while (remaining > 0 && !queue.isEmpty()) {
                RestingOrder resting = queue.peekFirst();
                long fill = Math.min(remaining, resting.remaining);
                remaining -= fill;
                resting.remaining -= fill;
                events.add(new TradeExecuted(incoming.getOrderId(), trade(incoming, resting.order, levelPrice, fill)));
                if (resting.remaining == 0) {
                    queue.pollFirst();
                    ordersById.remove(resting.order.getOrderId());
                }
            }
            if (queue.isEmpty()) {
                levels.remove();
            }
        }
        return remaining;
    }

    private static boolean crosses(Order incoming, long oppositePrice) {
        return incoming.getSide() == Side.BUY
                ? incoming.getPriceTicks() >= oppositePrice
                : incoming.getPriceTicks() <= oppositePrice;
    }

    private Trade trade(Order incoming, Order resting, long priceTicks, long quantity) {
        Order buy = incoming.getSide() == Side.BUY ? incoming : resting;
        Order sell = incoming.getSide() == Side.BUY ? resting : incoming;
        return new Trade(nextTradeId++, symbol, buy.getOrderId(), sell.getOrderId(), priceTicks, quantity);
    }

    private NavigableMap<Long, Deque<RestingOrder>> sideOf(Side side) {
        return side == Side.BUY ? bids : asks;
    }

    /** Mutable wrapper that tracks how much of a resting order is left. */
    private static final class RestingOrder {
        private final Order order;
        private long remaining;

        private RestingOrder(Order order, long remaining) {
            this.order = order;
            this.remaining = remaining;
        }
    }
}
