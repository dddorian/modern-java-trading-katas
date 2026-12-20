package com.modernjava.examples.sealed;

import com.modernjava.examples.sealed.Payment.Internal;
import com.modernjava.examples.sealed.Payment.Sepa;
import com.modernjava.examples.sealed.Payment.Wire;

/**
 * The same fee rules written the Java 11 way, for comparison. It compiles even if a
 * branch is missing; the mistake only shows up when that payment type arrives.
 */
public final class LegacyFeeCalculator {

    public long fee(Payment payment) {
        if (payment instanceof Wire) {
            Wire wire = (Wire) payment;
            return wire.urgent() ? 4_000 : 2_500;
        } else if (payment instanceof Sepa) {
            Sepa sepa = (Sepa) payment;
            return sepa.amountMinor() > 5_000_000 ? 100 : 20;
        } else if (payment instanceof Internal) {
            return 0;
        }
        throw new IllegalArgumentException("Unknown payment: " + payment);
    }
}
