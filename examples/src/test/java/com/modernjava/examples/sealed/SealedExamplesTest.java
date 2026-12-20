package com.modernjava.examples.sealed;

import com.modernjava.examples.sealed.Payment.Internal;
import com.modernjava.examples.sealed.Payment.Sepa;
import com.modernjava.examples.sealed.Payment.Wire;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class SealedExamplesTest {

    private final FeeCalculator calculator = new FeeCalculator();

    static Stream<Arguments> fees() {
        return Stream.of(
                Arguments.of(new Wire(1_000, "BARCGB22", true), 4_000L),
                Arguments.of(new Wire(1_000, "BARCGB22", false), 2_500L),
                Arguments.of(new Sepa(6_000_000, "DE89370400440532013000"), 100L),
                Arguments.of(new Sepa(1_000, "DE89370400440532013000"), 20L),
                Arguments.of(new Internal(1_000, "A", "B"), 0L));
    }

    @ParameterizedTest
    @MethodSource("fees")
    void guardsPickTheFirstMatchingCase(Payment payment, long expectedFee) {
        assertThat(calculator.fee(payment)).isEqualTo(expectedFee);
    }

    @ParameterizedTest
    @MethodSource("fees")
    void theLegacyVersionAgreesButIsNotCheckedByTheCompiler(Payment payment, long expectedFee) {
        assertThat(new LegacyFeeCalculator().fee(payment)).isEqualTo(expectedFee);
    }

    @Test
    void caseNullHandlesNullInsideTheSwitch() {
        assertThat(calculator.label(null)).isEqualTo("none");
    }

    @Test
    void withoutCaseNullASwitchThrowsNullPointerException() {
        assertThatThrownBy(() -> calculator.fee(null)).isInstanceOf(NullPointerException.class);
    }

    @Test
    void thePermittedSubclassesAreVisibleThroughReflection() {
        assertThat(Payment.class.isSealed()).isTrue();
        assertThat(Payment.class.getPermittedSubclasses())
                .containsExactly(Wire.class, Sepa.class, Internal.class);
    }

    @Test
    void permittedSubclassesAreFinalSealedOrNonSealed() {
        assertThat(Shape.Polygon.class.isSealed()).isTrue();
        assertThat(Shape.Freeform.class.isSealed()).isFalse();
        assertThat(new Shape.Square(3).area()).isEqualTo(9.0);
    }
}
