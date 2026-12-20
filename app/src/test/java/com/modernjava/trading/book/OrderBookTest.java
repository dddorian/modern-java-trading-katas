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
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class OrderBookTest {

    private final OrderBook book = new OrderBook("VOD.L");

    private static Order buy(String id, long price, long qty) {
        return new Order(id, "VOD.L", Side.BUY, price, qty);
    }

    private static Order sell(String id, long price, long qty) {
        return new Order(id, "VOD.L", Side.SELL, price, qty);
    }

    @Nested
    class Resting {

        @Test
        void orderThatDoesNotCrossRestsInTheBook() {
            List<OrderEvent> events = book.submit(buy("B1", 100, 10));

            assertThat(events).containsExactly(new OrderAccepted(buy("B1", 100, 10)));
            assertThat(book.bestBid()).isEqualTo(100L);
            assertThat(book.bestAsk()).isNull();
        }

        @Test
        void bidsAreSortedHighestFirstAndAsksLowestFirst() {
            book.submit(buy("B1", 99, 10));
            book.submit(buy("B2", 101, 5));
            book.submit(buy("B3", 101, 7));
            book.submit(sell("S1", 105, 3));
            book.submit(sell("S2", 103, 4));

            assertThat(book.depth(Side.BUY)).containsExactly(
                    new PriceLevel(101, 12, 2),
                    new PriceLevel(99, 10, 1));
            assertThat(book.depth(Side.SELL)).containsExactly(
                    new PriceLevel(103, 4, 1),
                    new PriceLevel(105, 3, 1));
        }
    }

    @Nested
    class Matching {

        @Test
        void fullFillAtTheRestingPrice() {
            book.submit(sell("S1", 100, 10));

            List<OrderEvent> events = book.submit(buy("B1", 102, 10));

            assertThat(events).containsExactly(
                    new OrderAccepted(buy("B1", 102, 10)),
                    new TradeExecuted("B1", new Trade(1, "VOD.L", "B1", "S1", 100, 10)));
            assertThat(book.bestAsk()).isNull();
            assertThat(book.bestBid()).isNull();
        }

        @Test
        void partialFillRestsTheRemainder() {
            book.submit(sell("S1", 100, 4));

            book.submit(buy("B1", 100, 10));

            assertThat(book.depth(Side.BUY)).containsExactly(new PriceLevel(100, 6, 1));
            assertThat(book.depth(Side.SELL)).isEmpty();
        }

        @Test
        void earlierOrderAtTheSamePriceTradesFirst() {
            book.submit(buy("B1", 100, 5));
            book.submit(buy("B2", 100, 5));

            List<OrderEvent> events = book.submit(sell("S1", 100, 7));

            assertThat(events).containsExactly(
                    new OrderAccepted(sell("S1", 100, 7)),
                    new TradeExecuted("S1", new Trade(1, "VOD.L", "B1", "S1", 100, 5)),
                    new TradeExecuted("S1", new Trade(2, "VOD.L", "B2", "S1", 100, 2)));
            assertThat(book.depth(Side.BUY)).containsExactly(new PriceLevel(100, 3, 1));
        }

        @Test
        void aggressiveOrderSweepsSeveralLevelsUntilItsLimit() {
            book.submit(sell("S1", 100, 2));
            book.submit(sell("S2", 101, 2));
            book.submit(sell("S3", 103, 2));

            List<OrderEvent> events = book.submit(buy("B1", 102, 10));

            assertThat(events).hasSize(3);
            assertThat(book.bestAsk()).isEqualTo(103L);
            assertThat(book.depth(Side.BUY)).containsExactly(new PriceLevel(102, 6, 1));
        }
    }

    @Nested
    class Cancelling {

        @Test
        void cancelRemovesTheRemainingQuantity() {
            book.submit(buy("B1", 100, 10));
            book.submit(sell("S1", 100, 3));

            OrderEvent event = book.cancel("B1");

            assertThat(event).isEqualTo(new OrderCancelled("B1", 7));
            assertThat(book.bestBid()).isNull();
        }

        @Test
        void cancellingAFilledOrderIsRejected() {
            book.submit(buy("B1", 100, 10));
            book.submit(sell("S1", 100, 10));

            assertThat(book.cancel("B1")).isEqualTo(new OrderRejected("B1", "unknown order"));
        }
    }

    @Nested
    class EndOfDay {

        @Test
        void expiresEveryRestingOrderAndEmptiesTheBook() {
            book.submit(buy("B1", 100, 10));
            book.submit(buy("B2", 101, 5));
            book.submit(sell("S1", 105, 3));
            book.submit(buy("B3", 105, 1));

            List<OrderEvent> events = book.endOfDay();

            assertThat(events).containsExactly(
                    new OrderExpired("B2", 5),
                    new OrderExpired("B1", 10),
                    new OrderExpired("S1", 2));
            assertThat(book.bestBid()).isNull();
            assertThat(book.bestAsk()).isNull();
            assertThat(book.cancel("B1")).isEqualTo(new OrderRejected("B1", "unknown order"));
        }
    }

    @Nested
    class Validation {

        @Test
        void rejectsNonPositiveQuantity() {
            assertThat(book.submit(buy("B1", 100, 0)))
                    .containsExactly(new OrderRejected("B1", "quantity must be positive"));
        }

        @Test
        void rejectsNonPositivePrice() {
            assertThat(book.submit(buy("B1", 0, 10)))
                    .containsExactly(new OrderRejected("B1", "price must be positive"));
        }

        @Test
        void rejectsOrdersForAnotherSymbol() {
            assertThat(book.submit(new Order("B1", "BARC.L", Side.BUY, 100, 10)))
                    .containsExactly(new OrderRejected("B1", "wrong symbol: BARC.L"));
        }

        @Test
        void rejectsDuplicateIdsOfRestingOrders() {
            book.submit(buy("B1", 100, 10));

            assertThat(book.submit(buy("B1", 101, 10)))
                    .containsExactly(new OrderRejected("B1", "duplicate order id"));
        }
    }
}
