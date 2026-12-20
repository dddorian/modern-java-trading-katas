package com.modernjava.trading.exercises;

import com.modernjava.trading.quotes.AggregatedQuote;
import com.modernjava.trading.quotes.AuditTrail;
import com.modernjava.trading.quotes.Quote;
import com.modernjava.trading.quotes.QuoteAggregator;
import com.modernjava.trading.quotes.RequestContext;
import com.modernjava.trading.quotes.SimulatedVenue;
import com.modernjava.trading.quotes.VenueClient;
import org.assertj.core.api.InstanceOfAssertFactories;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Exercise 6: virtual threads. Read docs/06-virtual-threads.md first.
 *
 * <p>Run with {@code ./mvnw -pl app test -Pexercises -Dgroups=e06}.
 */
@Tag("exercise")
@Tag("e06")
@DisplayName("Exercise 6: virtual threads")
class E06VirtualThreadsTest {

    private static final RequestContext CONTEXT = new RequestContext("trader-42", "req-1");

    @Test
    void aThousandSlowVenuesAllAnswerWithinTheTimeout() throws Exception {
        List<VenueClient> venues = new ArrayList<>();
        for (int i = 0; i < 1_000; i++) {
            venues.add(SimulatedVenue.quoting("V" + i, 100, 104, 10, Duration.ofMillis(100)));
        }

        try (QuoteAggregator aggregator = QuoteAggregator.create(venues, Duration.ofSeconds(1), new AuditTrail())) {
            AggregatedQuote quote = RequestContext.callAs(CONTEXT, () -> aggregator.aggregate("VOD.L"));

            // extracting(...) reads a getter or a record component, so this works before and after exercise 1
            assertThat(quote).extracting("respondedVenues").asInstanceOf(InstanceOfAssertFactories.LIST).hasSize(1_000);
        }
    }

    @Test
    void venueCallsRunOnVirtualThreads() throws Exception {
        Set<Boolean> virtual = ConcurrentHashMap.newKeySet();
        VenueClient recording = new VenueClient() {
            @Override
            public String name() {
                return "REC";
            }

            @Override
            public Quote fetchQuote(String symbol) {
                virtual.add(Thread.currentThread().isVirtual());
                return new Quote("REC", symbol, 100, 1, 101, 1);
            }
        };

        try (QuoteAggregator aggregator = QuoteAggregator.create(List.of(recording), Duration.ofSeconds(1), new AuditTrail())) {
            RequestContext.callAs(CONTEXT, () -> aggregator.aggregate("VOD.L"));
        }

        assertThat(virtual).containsExactly(true);
    }
}
