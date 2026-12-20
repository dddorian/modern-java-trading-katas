package com.modernjava.trading.tape;

import com.modernjava.trading.domain.Trade;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class TradeTapeTest {

    private static Trade trade(long id) {
        return new Trade(id, "VOD.L", "B" + id, "S" + id, 100 + id, 10);
    }

    @Test
    void emptyTapeHasNoLatestOrOldest() {
        TradeTape tape = new TradeTape(3);

        assertThat(tape.latest()).isEmpty();
        assertThat(tape.oldest()).isEmpty();
        assertThat(tape.newestFirst()).isEmpty();
    }

    @Test
    void keepsTradesInArrivalOrderBelowCapacity() {
        TradeTape tape = new TradeTape(3);
        tape.add(trade(1));
        tape.add(trade(2));

        assertThat(tape.oldestFirst()).containsExactly(trade(1), trade(2));
        assertThat(tape.newestFirst()).containsExactly(trade(2), trade(1));
        assertThat(tape.latest()).contains(trade(2));
        assertThat(tape.oldest()).contains(trade(1));
    }

    @Test
    void rejectsNonPositiveCapacity() {
        assertThatThrownBy(() -> new TradeTape(0)).isInstanceOf(IllegalArgumentException.class);
    }
}
