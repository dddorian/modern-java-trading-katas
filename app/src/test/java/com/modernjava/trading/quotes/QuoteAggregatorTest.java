package com.modernjava.trading.quotes;

import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class QuoteAggregatorTest {

    private static final Duration FAST = Duration.ofMillis(10);
    private static final Duration SLOW = Duration.ofSeconds(5);
    private static final Duration TIMEOUT = Duration.ofMillis(300);

    private static final RequestContext CONTEXT = new RequestContext("trader-42", "req-1");

    private final AuditTrail audit = new AuditTrail();

    private static <T> T inContext(ScopedValue.CallableOp<T, Exception> work) throws Exception {
        return RequestContext.callAs(CONTEXT, work);
    }

    private QuoteAggregator aggregatorFor(VenueClient... venues) {
        return new QuoteAggregator(List.of(venues), TIMEOUT, audit);
    }

    @Test
    void picksTheBestBidAndOfferAcrossVenues() throws Exception {
        QuoteAggregator aggregator = aggregatorFor(
                SimulatedVenue.quoting("LSE", 100, 104, 500, FAST),
                SimulatedVenue.quoting("CHIX", 101, 105, 300, FAST),
                SimulatedVenue.quoting("TRQ", 99, 103, 200, FAST));

        AggregatedQuote quote = inContext(() -> aggregator.aggregate("VOD.L"));

        assertThat(quote.bestBidTicks()).isEqualTo(101);
        assertThat(quote.bestBidVenue()).isEqualTo("CHIX");
        assertThat(quote.bestAskTicks()).isEqualTo(103);
        assertThat(quote.bestAskVenue()).isEqualTo("TRQ");
        assertThat(quote.respondedVenues()).containsExactlyInAnyOrder("LSE", "CHIX", "TRQ");
    }

    @Test
    void skipsVenuesThatFail() throws Exception {
        QuoteAggregator aggregator = aggregatorFor(
                SimulatedVenue.quoting("LSE", 100, 104, 500, FAST),
                SimulatedVenue.failing("CHIX", FAST));

        AggregatedQuote quote = inContext(() -> aggregator.aggregate("VOD.L"));

        assertThat(quote.respondedVenues()).containsExactly("LSE");
        assertThat(audit.entries()).contains("req-1 trader-42 CHIX FAILED");
    }

    @Test
    void skipsVenuesThatAreTooSlowAndReturnWithinTheTimeout() throws Exception {
        QuoteAggregator aggregator = aggregatorFor(
                SimulatedVenue.quoting("LSE", 100, 104, 500, FAST),
                SimulatedVenue.quoting("SLOW", 110, 111, 500, SLOW));

        long start = System.nanoTime();
        AggregatedQuote quote = inContext(() -> aggregator.aggregate("VOD.L"));
        Duration elapsed = Duration.ofNanos(System.nanoTime() - start);

        assertThat(quote.respondedVenues()).containsExactly("LSE");
        assertThat(elapsed).isLessThan(Duration.ofSeconds(2));
        assertThat(audit.entries()).contains("req-1 trader-42 SLOW TIMEOUT");
    }

    @Test
    void auditEntriesCarryTheCallersContextFromPoolThreads() throws Exception {
        QuoteAggregator aggregator = aggregatorFor(
                SimulatedVenue.quoting("LSE", 100, 104, 500, FAST),
                SimulatedVenue.quoting("CHIX", 101, 105, 300, FAST));

        inContext(() -> aggregator.aggregate("VOD.L"));

        assertThat(audit.entries()).containsExactlyInAnyOrder(
                "req-1 trader-42 LSE OK",
                "req-1 trader-42 CHIX OK");
    }

    @Test
    void firmQuoteComesFromTheFastestVenue() throws Exception {
        QuoteAggregator aggregator = aggregatorFor(
                SimulatedVenue.quoting("LSE", 100, 104, 500, Duration.ofMillis(200)),
                SimulatedVenue.quoting("CHIX", 101, 105, 300, FAST));

        assertThat(inContext(() -> aggregator.firmQuote("VOD.L")).venue()).isEqualTo("CHIX");
    }

    @Test
    void failsWhenNoVenueAnswers() {
        QuoteAggregator aggregator = aggregatorFor(
                SimulatedVenue.failing("LSE", FAST),
                SimulatedVenue.quoting("SLOW", 110, 111, 500, SLOW));

        assertThatThrownBy(() -> inContext(() -> aggregator.aggregate("VOD.L")))
                .isInstanceOf(NoQuotesException.class)
                .hasMessageContaining("VOD.L");
    }
}
