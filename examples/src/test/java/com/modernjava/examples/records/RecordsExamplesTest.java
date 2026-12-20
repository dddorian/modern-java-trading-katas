package com.modernjava.examples.records;

import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class RecordsExamplesTest {

    @Nested
    class WhatTheCompilerGenerates {

        @Test
        void equalsAndHashCodeUseEveryComponent() {
            assertThat(Money.of(100, "GBP")).isEqualTo(Money.of(100, "GBP"))
                    .hasSameHashCodeAs(Money.of(100, "GBP"))
                    .isNotEqualTo(Money.of(100, "USD"));
        }

        @Test
        void accessorsAreNamedAfterTheComponentsWithNoGetPrefix() {
            Money money = Money.of(250, "EUR");

            assertThat(money.minorUnits()).isEqualTo(250);
            assertThat(money.currency().getCurrencyCode()).isEqualTo("EUR");
        }

        @Test
        void toStringListsTheComponents() {
            assertThat(Money.of(5, "GBP")).hasToString("Money[minorUnits=5, currency=GBP]");
        }

        @Test
        void reflectionKnowsItIsARecord() {
            assertThat(Money.class.isRecord()).isTrue();
            assertThat(Arrays.stream(Money.class.getRecordComponents()).map(c -> c.getName()))
                    .containsExactly("minorUnits", "currency");
        }
    }

    @Nested
    class CompactConstructor {

        @Test
        void validatesBeforeTheFieldsAreAssigned() {
            assertThatThrownBy(() -> Money.of(-1, "GBP"))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("negative");
        }

        @Test
        void canReplaceAParameterBeforeItIsStored() {
            List<String> symbols = new ArrayList<>(List.of("VOD.L"));
            Basket basket = new Basket("telecoms", symbols);

            symbols.add("BT.L");

            assertThat(basket.symbols()).containsExactly("VOD.L");
            assertThatThrownBy(() -> basket.symbols().add("BT.L"))
                    .isInstanceOf(UnsupportedOperationException.class);
        }

        @Test
        void withoutTheCopyTheRecordIsOnlyShallowlyImmutable() {
            List<String> symbols = new ArrayList<>(List.of("VOD.L"));
            NaiveBasket basket = new NaiveBasket("telecoms", symbols);
            NaiveBasket before = new NaiveBasket("telecoms", List.of("VOD.L"));

            symbols.add("BT.L");

            assertThat(basket.symbols()).containsExactly("VOD.L", "BT.L");
            assertThat(basket).isNotEqualTo(before);
        }
    }

    @Nested
    class Behaviour {

        @Test
        void methodsReturnNewInstancesInsteadOfMutating() {
            Money tenPounds = Money.of(1000, "GBP");

            Money total = tenPounds.plus(Money.of(250, "GBP"));

            assertThat(total).isEqualTo(Money.of(1250, "GBP"));
            assertThat(tenPounds).isEqualTo(Money.of(1000, "GBP"));
            assertThat(tenPounds.withMinorUnits(1)).isEqualTo(Money.of(1, "GBP"));
        }

        @Test
        void localRecordsNameIntermediateResults() {
            Map<String, Double> moves = Map.of("VOD.L", -4.0, "BARC.L", 2.5, "LLOY.L", 6.1);

            assertThat(TopMovers.byAbsoluteMove(moves, 2)).containsExactly("LLOY.L", "VOD.L");
        }
    }
}
