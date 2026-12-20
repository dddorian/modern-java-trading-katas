package com.modernjava.trading.exercises;

import com.modernjava.trading.quotes.AuditTrail;
import com.modernjava.trading.quotes.NoQuotesException;
import com.modernjava.trading.quotes.Quote;
import com.modernjava.trading.quotes.QuoteAggregator;
import com.modernjava.trading.quotes.RequestContext;
import com.modernjava.trading.quotes.SimulatedVenue;
import com.modernjava.trading.quotes.VenueClient;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Exercise 7: structured concurrency. Read docs/07-structured-concurrency.md first.
 * Do exercise 6 before this one.
 *
 * <p>Run with {@code ./mvnw -pl app test -Pexercises -Dgroups=e07}.
 */
@Tag("exercise")
@Tag("e07")
@DisplayName("Exercise 7: structured concurrency")
class E07StructuredConcurrencyTest {

    private static final RequestContext CONTEXT = new RequestContext("trader-42", "req-1");
    private static final Duration TIMEOUT = Duration.ofMillis(500);

    /** A venue that never answers, and counts down when its call is interrupted. */
    private static final class HangingVenue implements VenueClient {
        final CountDownLatch interrupted = new CountDownLatch(1);

        @Override
        public String name() {
            return "HANG";
        }

        @Override
        public Quote fetchQuote(String symbol) throws InterruptedException {
            try {
                Thread.sleep(Duration.ofSeconds(30));
                return new Quote("HANG", symbol, 1, 1, 2, 1);
            } catch (InterruptedException e) {
                interrupted.countDown();
                throw e;
            }
        }
    }

    private static Quote firmQuote(QuoteAggregator aggregator) throws Exception {
        return RequestContext.callAs(CONTEXT, () -> aggregator.firmQuote("VOD.L"));
    }

    @Test
    void theFirstSuccessfulVenueWinsEvenIfAnotherFailsSooner() throws Exception {
        List<VenueClient> venues = List.of(
                SimulatedVenue.failing("BROKEN", Duration.ofMillis(5)),
                SimulatedVenue.quoting("LSE", 100, 104, 500, Duration.ofMillis(100)));

        try (QuoteAggregator aggregator = QuoteAggregator.create(venues, TIMEOUT, new AuditTrail())) {
            // extracting(...) reads a getter or a record component, so this works before and after exercise 1
            assertThat(firmQuote(aggregator)).extracting("venue").isEqualTo("LSE");
        }
    }

    @Test
    void losingVenueCallsAreInterruptedOnceThereIsAWinner() throws Exception {
        HangingVenue hanging = new HangingVenue();
        List<VenueClient> venues = List.of(hanging, SimulatedVenue.quoting("LSE", 100, 104, 500, Duration.ofMillis(20)));

        try (QuoteAggregator aggregator = QuoteAggregator.create(venues, TIMEOUT, new AuditTrail())) {
            firmQuote(aggregator);

            assertThat(hanging.interrupted.await(200, TimeUnit.MILLISECONDS))
                    .as("the losing venue call should be interrupted when firmQuote returns")
                    .isTrue();
        }
    }

    @Test
    void failsWithNoQuotesWhenEveryVenueFails() {
        List<VenueClient> venues = List.of(
                SimulatedVenue.failing("A", Duration.ofMillis(5)),
                SimulatedVenue.failing("B", Duration.ofMillis(10)));

        try (QuoteAggregator aggregator = QuoteAggregator.create(venues, TIMEOUT, new AuditTrail())) {
            assertThatThrownBy(() -> firmQuote(aggregator)).isInstanceOf(NoQuotesException.class);
        }
    }

    @Test
    void timesOutAndInterruptsVenuesThatNeverAnswer() throws Exception {
        HangingVenue hanging = new HangingVenue();

        try (QuoteAggregator aggregator = QuoteAggregator.create(List.of(hanging), TIMEOUT, new AuditTrail())) {
            long start = System.nanoTime();
            assertThatThrownBy(() -> firmQuote(aggregator)).isInstanceOf(NoQuotesException.class);

            assertThat(Duration.ofNanos(System.nanoTime() - start)).isLessThan(Duration.ofSeconds(2));
            assertThat(hanging.interrupted.await(200, TimeUnit.MILLISECONDS)).isTrue();
        }
    }
}
