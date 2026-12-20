package com.modernjava.examples.patterns;

/** A tiny FX product model: records nested inside records, under a sealed interface. */
public sealed interface FxProduct {

    /** One exchange of currency on one date. Positive notional means we receive it. */
    record Leg(String currency, long notional, String valueDate) {
    }

    record Spot(Leg leg) implements FxProduct {
    }

    record Forward(Leg leg, double forwardPoints) implements FxProduct {
    }

    /** A near leg and an opposite far leg. */
    record Swap(Leg near, Leg far) implements FxProduct {
    }
}
