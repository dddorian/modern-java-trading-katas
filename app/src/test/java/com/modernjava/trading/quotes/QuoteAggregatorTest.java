package com.modernjava.trading.quotes;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class QuoteAggregatorTest {

    private static final Duration FAST = Duration.ofMillis(10);
    private static final Duration SLOW = Duration.ofSeconds(5);
    private static final Duration TIMEOUT = Duration.ofMillis(300);

    private final AuditTrail audit = new AuditTrail();
    private ExecutorService executor;

    @BeforeEach
    void setUp() {
        executor = Executors.newFixedThreadPool(4);
        RequestContext.set(new RequestContext("trader-42", "req-1"));
    }

    @AfterEach
    void tearDown() {
        RequestContext.clear();
        executor.shutdownNow();
    }

    private QuoteAggregator aggregatorFor(VenueClient... venues) {
        return new QuoteAggregator(List.of(venues), executor, TIMEOUT, audit);
    }

    @Test
    void picksTheBestBidAndOfferAcrossVenues() throws Exception {
        QuoteAggregator aggregator = aggregatorFor(
                SimulatedVenue.quoting("LSE", 100, 104, 500, FAST),
                SimulatedVenue.quoting("CHIX", 101, 105, 300, FAST),
                SimulatedVenue.quoting("TRQ", 99, 103, 200, FAST));

        AggregatedQuote quote = aggregator.aggregate("VOD.L");

        assertThat(quote.getBestBidTicks()).isEqualTo(101);
        assertThat(quote.getBestBidVenue()).isEqualTo("CHIX");
        assertThat(quote.getBestAskTicks()).isEqualTo(103);
        assertThat(quote.getBestAskVenue()).isEqualTo("TRQ");
        assertThat(quote.getRespondedVenues()).containsExactlyInAnyOrder("LSE", "CHIX", "TRQ");
    }

    @Test
    void skipsVenuesThatFail() throws Exception {
        QuoteAggregator aggregator = aggregatorFor(
                SimulatedVenue.quoting("LSE", 100, 104, 500, FAST),
                SimulatedVenue.failing("CHIX", FAST));

        AggregatedQuote quote = aggregator.aggregate("VOD.L");

        assertThat(quote.getRespondedVenues()).containsExactly("LSE");
        assertThat(audit.entries()).contains("req-1 trader-42 CHIX FAILED");
    }

    @Test
    void skipsVenuesThatAreTooSlowAndReturnWithinTheTimeout() throws Exception {
        QuoteAggregator aggregator = aggregatorFor(
                SimulatedVenue.quoting("LSE", 100, 104, 500, FAST),
                SimulatedVenue.quoting("SLOW", 110, 111, 500, SLOW));

        long start = System.nanoTime();
        AggregatedQuote quote = aggregator.aggregate("VOD.L");
        Duration elapsed = Duration.ofNanos(System.nanoTime() - start);

        assertThat(quote.getRespondedVenues()).containsExactly("LSE");
        assertThat(elapsed).isLessThan(Duration.ofSeconds(2));
        assertThat(audit.entries()).contains("req-1 trader-42 SLOW TIMEOUT");
    }

    @Test
    void auditEntriesCarryTheCallersContextFromPoolThreads() throws Exception {
        QuoteAggregator aggregator = aggregatorFor(
                SimulatedVenue.quoting("LSE", 100, 104, 500, FAST),
                SimulatedVenue.quoting("CHIX", 101, 105, 300, FAST));

        aggregator.aggregate("VOD.L");

        assertThat(audit.entries()).containsExactlyInAnyOrder(
                "req-1 trader-42 LSE OK",
                "req-1 trader-42 CHIX OK");
    }

    @Test
    void firmQuoteComesFromTheFastestVenue() throws Exception {
        QuoteAggregator aggregator = aggregatorFor(
                SimulatedVenue.quoting("LSE", 100, 104, 500, Duration.ofMillis(200)),
                SimulatedVenue.quoting("CHIX", 101, 105, 300, FAST));

        assertThat(aggregator.firmQuote("VOD.L").getVenue()).isEqualTo("CHIX");
    }

    @Test
    void failsWhenNoVenueAnswers() {
        QuoteAggregator aggregator = aggregatorFor(
                SimulatedVenue.failing("LSE", FAST),
                SimulatedVenue.quoting("SLOW", 110, 111, 500, SLOW));

        assertThatThrownBy(() -> aggregator.aggregate("VOD.L"))
                .isInstanceOf(NoQuotesException.class)
                .hasMessageContaining("VOD.L");
    }
}
