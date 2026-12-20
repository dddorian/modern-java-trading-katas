package com.modernjava.examples.structured;

import java.time.Duration;
import java.util.concurrent.StructuredTaskScope;
import java.util.concurrent.StructuredTaskScope.Joiner;
import java.util.concurrent.StructuredTaskScope.Subtask;

/**
 * Before sending an order we need both a price and the client's credit headroom.
 * Both calls run at once; if either fails, the other is cancelled and the error is
 * thrown to the caller. Neither thread can outlive {@link #check}.
 */
public final class PreTradeCheck {

    public interface PriceService {
        long price(String symbol) throws Exception;
    }

    public interface CreditService {
        long headroom(String client) throws Exception;
    }

    public record Result(long price, long headroom) {
        public boolean affordable(long quantity) {
            return price * quantity <= headroom;
        }
    }

    private final PriceService prices;
    private final CreditService credit;
    private final Duration timeout;

    public PreTradeCheck(PriceService prices, CreditService credit, Duration timeout) {
        this.prices = prices;
        this.credit = credit;
        this.timeout = timeout;
    }

    public Result check(String client, String symbol) throws InterruptedException {
        try (var scope = StructuredTaskScope.open(Joiner.awaitAllSuccessfulOrThrow(),
                cf -> cf.withTimeout(timeout).withName("pre-trade-check"))) {
            Subtask<Long> price = scope.fork(() -> prices.price(symbol));
            Subtask<Long> headroom = scope.fork(() -> credit.headroom(client));

            scope.join();   // throws FailedException if either failed, TimeoutException on timeout

            return new Result(price.get(), headroom.get());
        }
    }
}
