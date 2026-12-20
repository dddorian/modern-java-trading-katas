package com.modernjava.trading.exercises;

import com.modernjava.trading.quotes.AuditTrail;
import com.modernjava.trading.quotes.NoQuotesException;
import com.modernjava.trading.quotes.QuoteAggregator;
import com.modernjava.trading.quotes.RequestContext;
import com.modernjava.trading.quotes.SimulatedVenue;
import com.modernjava.trading.quotes.TradingDesk;
import com.modernjava.trading.quotes.VenueClient;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;
import java.time.Duration;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Exercise 8: scoped values. Read docs/08-scoped-values.md first.
 * Do exercises 6 and 7 before this one.
 *
 * <p>Run with {@code ./mvnw -pl app test -Pexercises -Dgroups=e08}.
 */
@Tag("exercise")
@Tag("e08")
@DisplayName("Exercise 8: scoped values")
class E08ScopedValuesTest {

    private static final Duration FAST = Duration.ofMillis(5);

    @Test
    void noContextIsLeftBehindAfterAFailedRequest() {
        List<VenueClient> venues = List.of(SimulatedVenue.failing("LSE", FAST));

        try (QuoteAggregator aggregator = QuoteAggregator.create(venues, Duration.ofSeconds(1), new AuditTrail())) {
            TradingDesk desk = new TradingDesk(aggregator);

            assertThatThrownBy(() -> desk.requestQuote("alice", "VOD.L")).isInstanceOf(NoQuotesException.class);

            assertThat(RequestContext.isSet())
                    .as("alice's context must not leak to the next request on this thread")
                    .isFalse();
        }
    }

    @Test
    void concurrentRequestsEachSeeTheirOwnContext() throws Exception {
        AuditTrail audit = new AuditTrail();
        List<VenueClient> venues = List.of(SimulatedVenue.quoting("LSE", 100, 104, 500, Duration.ofMillis(50)));

        try (QuoteAggregator aggregator = QuoteAggregator.create(venues, Duration.ofSeconds(1), audit);
             var requests = Executors.newVirtualThreadPerTaskExecutor()) {
            TradingDesk desk = new TradingDesk(aggregator);
            Future<?> alice = requests.submit(() -> desk.requestQuote("alice", "VOD.L"));
            Future<?> bob = requests.submit(() -> desk.requestQuote("bob", "VOD.L"));
            alice.get();
            bob.get();
        }

        assertThat(audit.entries())
                .hasSize(2)
                .anyMatch(e -> e.endsWith("alice LSE OK"))
                .anyMatch(e -> e.endsWith("bob LSE OK"));
    }

    @Test
    void requestContextIsCarriedByAScopedValueNotAThreadLocal() {
        List<Class<?>> fieldTypes = Arrays.stream(RequestContext.class.getDeclaredFields())
                .<Class<?>>map(Field::getType)
                .toList();

        assertThat(fieldTypes).doesNotContain(ThreadLocal.class).contains(ScopedValue.class);
    }
}
