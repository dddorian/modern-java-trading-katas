package com.modernjava.examples.sequenced;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.SequencedMap;
import java.util.SequencedSet;
import java.util.TreeMap;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.entry;

class SequencedExamplesTest {

    @Test
    void listsHaveNamedEnds() {
        List<String> venues = new ArrayList<>(List.of("LSE", "CHIX", "TRQ"));

        assertThat(venues.getFirst()).isEqualTo("LSE");      // was venues.get(0)
        assertThat(venues.getLast()).isEqualTo("TRQ");       // was venues.get(venues.size() - 1)

        venues.addFirst("BATS");
        venues.removeLast();

        assertThat(venues).containsExactly("BATS", "LSE", "CHIX");
    }

    @Test
    void getFirstOnAnEmptyListThrowsInsteadOfReturningNull() {
        assertThatThrownBy(() -> new ArrayList<String>().getFirst()).isInstanceOf(NoSuchElementException.class);
    }

    @Test
    void reversedIsAViewThatWritesThrough() {
        List<Integer> numbers = new ArrayList<>(List.of(1, 2, 3));
        List<Integer> reversed = numbers.reversed();

        numbers.add(4);
        reversed.addFirst(5);   // the first of the reversed view is the end of the original

        assertThat(reversed).containsExactly(5, 4, 3, 2, 1);
        assertThat(numbers).containsExactly(1, 2, 3, 4, 5);
    }

    @Test
    void linkedHashSetCanMoveAnElementToEitherEnd() {
        SequencedSet<String> recentlyViewed = new LinkedHashSet<>(List.of("VOD.L", "BARC.L", "LLOY.L"));

        recentlyViewed.addFirst("LLOY.L");   // already present: moved to the front

        assertThat(recentlyViewed).containsExactly("LLOY.L", "VOD.L", "BARC.L");
    }

    @Test
    void sequencedMapsHaveFirstAndLastEntries() {
        SequencedMap<String, Long> lastTrade = new LinkedHashMap<>();
        lastTrade.put("VOD.L", 100L);
        lastTrade.put("BARC.L", 200L);
        lastTrade.putFirst("LLOY.L", 50L);

        assertThat(lastTrade.firstEntry()).isEqualTo(entry("LLOY.L", 50L));
        assertThat(lastTrade.lastEntry()).isEqualTo(entry("BARC.L", 200L));
        assertThat(lastTrade.pollLastEntry()).isEqualTo(entry("BARC.L", 200L));
        assertThat(lastTrade.sequencedKeySet().reversed()).containsExactly("VOD.L", "LLOY.L");
    }

    @Test
    void sortedCollectionsAreSequencedButRejectAddFirst() {
        TreeMap<Long, String> bids = new TreeMap<>(Collections.reverseOrder());
        bids.put(100L, "a");
        bids.put(101L, "b");

        assertThat(bids.firstEntry().getKey()).isEqualTo(101L);
        assertThatThrownBy(() -> bids.putFirst(99L, "c")).isInstanceOf(UnsupportedOperationException.class);
    }

    @Test
    void priceHistoryKeepsTheLastNAndOffersALiveNewestFirstView() {
        PriceHistory history = new PriceHistory(3);
        var view = history.newestFirst();

        for (long price = 100; price <= 104; price++) {
            history.record(price);
        }

        assertThat(history.snapshot()).containsExactly(102L, 103L, 104L);
        assertThat(view).containsExactly(104L, 103L, 102L);
        assertThat(history.latest()).contains(104L);
        assertThatThrownBy(view::removeFirst).isInstanceOf(UnsupportedOperationException.class);
    }
}
