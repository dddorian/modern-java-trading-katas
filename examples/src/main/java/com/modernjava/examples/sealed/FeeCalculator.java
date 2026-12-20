package com.modernjava.examples.sealed;

import com.modernjava.examples.sealed.Payment.Internal;
import com.modernjava.examples.sealed.Payment.Sepa;
import com.modernjava.examples.sealed.Payment.Wire;

/**
 * Shows a switch expression with type patterns, guards ({@code when}), and no
 * {@code default}: delete a case and the class stops compiling.
 */
public final class FeeCalculator {

    /** Fee in minor units. */
    public long fee(Payment payment) {
        return switch (payment) {
            case Wire w when w.urgent() -> 4_000;
            case Wire w -> 2_500;
            case Sepa s when s.amountMinor() > 5_000_000 -> 100;
            case Sepa s -> 20;
            case Internal i -> 0;
        };
    }

    /** {@code case null} handles null inside the switch instead of throwing. */
    public String label(Payment payment) {
        return switch (payment) {
            case null -> "none";
            case Wire w -> "wire to " + w.swiftCode();
            case Sepa s -> "SEPA to " + s.iban();
            case Internal i -> "internal to " + i.toAccount();
        };
    }
}
