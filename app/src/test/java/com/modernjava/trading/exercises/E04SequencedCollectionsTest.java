package com.modernjava.trading.exercises;

import com.modernjava.trading.domain.Trade;
import com.modernjava.trading.tape.TradeTape;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Exercise 4: sequenced collections. Read docs/04-sequenced-collections.md first.
 *
 * <p>Run with {@code ./mvnw -pl app test -Pexercises -Dgroups=e04}.
 */
@Tag("exercise")
@Tag("e04")
@DisplayName("Exercise 4: sequenced collections")
class E04SequencedCollectionsTest {

    private static Trade trade(long id) {
        return new Trade(id, "VOD.L", "B" + id, "S" + id, 100 + id, 10);
    }

    private static TradeTape tapeWith(int capacity, int trades) {
        TradeTape tape = new TradeTape(capacity);
        for (int id = 1; id <= trades; id++) {
            tape.add(trade(id));
        }
        return tape;
    }

    @Test
    void dropsTheOldestTradeWhenFull() {
        TradeTape tape = tapeWith(3, 4);

        assertThat(tape.oldestFirst()).containsExactly(trade(2), trade(3), trade(4));
        assertThat(tape.latest()).contains(trade(4));
        assertThat(tape.oldest()).contains(trade(2));
    }

    @Test
    void newestFirstIsALiveViewNotACopy() {
        TradeTape tape = tapeWith(3, 2);
        List<Trade> screen = tape.newestFirst();

        tape.add(trade(3));

        assertThat(screen).containsExactly(trade(3), trade(2), trade(1));
    }

    @Test
    void newestFirstCannotBeModifiedByTheScreen() {
        List<Trade> screen = tapeWith(3, 2).newestFirst();

        assertThatThrownBy(() -> screen.add(trade(9))).isInstanceOf(UnsupportedOperationException.class);
        assertThatThrownBy(screen::removeFirst).isInstanceOf(UnsupportedOperationException.class);
    }
}
