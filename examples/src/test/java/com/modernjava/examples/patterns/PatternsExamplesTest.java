package com.modernjava.examples.patterns;

import com.modernjava.examples.patterns.FxProduct.Forward;
import com.modernjava.examples.patterns.FxProduct.Leg;
import com.modernjava.examples.patterns.FxProduct.Spot;
import com.modernjava.examples.patterns.FxProduct.Swap;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class PatternsExamplesTest {

    private final FxRisk risk = new FxRisk();

    private static final Swap EUR_SWAP = new Swap(
            new Leg("EUR", 1_000_000, "2026-12-22"),
            new Leg("EUR", -1_000_000, "2027-03-22"));

    @Test
    void deconstructsNestedRecordsInASwitch() {
        assertThat(risk.netExposure(new Spot(new Leg("EUR", 500, "2026-12-22")), "EUR")).isEqualTo(500);
        assertThat(risk.netExposure(new Forward(new Leg("USD", -200, "2027-01-15"), 12.5), "USD")).isEqualTo(-200);
        assertThat(risk.netExposure(EUR_SWAP, "EUR")).isZero();
    }

    @Test
    void aGuardThatFailsFallsThroughToALaterCase() {
        assertThat(risk.netExposure(new Spot(new Leg("GBP", 500, "2026-12-22")), "EUR")).isZero();
    }

    @Test
    void recordPatternsWorkWithInstanceof() {
        Swap uneven = new Swap(new Leg("EUR", 1_000, "d1"), new Leg("EUR", -900, "d2"));

        assertThat(risk.isEvenSwap(EUR_SWAP)).isTrue();
        assertThat(risk.isEvenSwap(uneven)).isFalse();
        assertThat(risk.isEvenSwap(new Spot(new Leg("EUR", 1, "d1")))).isFalse();
        assertThat(risk.isEvenSwapJava11(EUR_SWAP)).isTrue();
    }

    @Test
    void typeArgumentsAreInferredForGenericRecords() {
        assertThat(Box.describe(new Box<>("hello"))).isEqualTo("text: hello");
        assertThat(Box.describe(new Box<>(7))).isEqualTo("number: 7");
        assertThat(Box.describe(new Box<>(700))).isEqualTo("big number: 700");
        assertThat(Box.describe(new Box<>(1.5))).isEqualTo("something else: 1.5");
    }

    @Test
    void aNullComponentDoesNotMatchANestedRecordPattern() {
        FxProduct broken = new Spot(null);

        assertThat(broken instanceof Spot(Leg(_, _, _))).isFalse();
        assertThat(broken instanceof Spot(var leg) && leg == null).isTrue();
    }
}
