package com.modernjava.examples.sealed;

/**
 * A payment instruction. The {@code permits} clause lists every implementation, so
 * the compiler knows the full set of cases and can check a switch for completeness.
 */
public sealed interface Payment permits Payment.Wire, Payment.Sepa, Payment.Internal {

    long amountMinor();

    /** An international wire, which may go through intermediary banks. */
    record Wire(long amountMinor, String swiftCode, boolean urgent) implements Payment {
    }

    /** A euro transfer within the SEPA zone. */
    record Sepa(long amountMinor, String iban) implements Payment {
    }

    /** A transfer between two accounts at the same bank. */
    record Internal(long amountMinor, String fromAccount, String toAccount) implements Payment {
    }
}
