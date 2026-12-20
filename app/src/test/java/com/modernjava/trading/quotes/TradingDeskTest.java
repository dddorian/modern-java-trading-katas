package com.modernjava.trading.quotes;

import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class TradingDeskTest {

    @Test
    void tagsVenueCallsWithTheTraderAndANewCorrelationId() throws Exception {
        AuditTrail audit = new AuditTrail();
        List<VenueClient> venues = List.of(SimulatedVenue.quoting("LSE", 100, 104, 500, Duration.ofMillis(5)));
        try (QuoteAggregator aggregator = QuoteAggregator.create(venues, Duration.ofSeconds(1), audit)) {
            TradingDesk desk = new TradingDesk(aggregator);

            desk.requestQuote("alice", "VOD.L");
            desk.requestQuote("bob", "VOD.L");

            assertThat(audit.entries()).containsExactly("req-1 alice LSE OK", "req-2 bob LSE OK");
            assertThat(RequestContext.isSet()).isFalse();
        }
    }
}
