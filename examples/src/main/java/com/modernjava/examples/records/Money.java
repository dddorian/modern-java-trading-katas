package com.modernjava.examples.records;

import java.util.Currency;
import java.util.Objects;

/**
 * An amount in minor units (pence, cents) of one currency.
 *
 * <p>Shows: a compact constructor for validation, a static factory, a derived
 * method, and returning a new record instead of mutating ("wither" style).
 */
public record Money(long minorUnits, Currency currency) {

    public Money {
        Objects.requireNonNull(currency, "currency");
        if (minorUnits < 0) {
            throw new IllegalArgumentException("amount must not be negative: " + minorUnits);
        }
    }

    public static Money of(long minorUnits, String currencyCode) {
        return new Money(minorUnits, Currency.getInstance(currencyCode));
    }

    public Money plus(Money other) {
        if (!currency.equals(other.currency)) {
            throw new IllegalArgumentException("currency mismatch: " + currency + " vs " + other.currency);
        }
        return new Money(Math.addExact(minorUnits, other.minorUnits), currency);
    }

    public Money withMinorUnits(long newMinorUnits) {
        return new Money(newMinorUnits, currency);
    }
}
