package com.modernjava.examples.patterns;

import com.modernjava.examples.patterns.FxProduct.Forward;
import com.modernjava.examples.patterns.FxProduct.Leg;
import com.modernjava.examples.patterns.FxProduct.Spot;
import com.modernjava.examples.patterns.FxProduct.Swap;

/**
 * Shows record patterns: deconstructing records in a switch or instanceof,
 * nesting them, using {@code var}, unnamed {@code _} for parts you ignore, and guards.
 */
public final class FxRisk {

    /** Net notional in the given currency across all legs of the product. */
    public long netExposure(FxProduct product, String currency) {
        return switch (product) {
            case Spot(Leg(var ccy, var notional, _)) when ccy.equals(currency) -> notional;
            case Forward(Leg(var ccy, var notional, _), _) when ccy.equals(currency) -> notional;
            case Swap(Leg(var nearCcy, var near, _), Leg(var farCcy, var far, _)) ->
                    (nearCcy.equals(currency) ? near : 0) + (farCcy.equals(currency) ? far : 0);
            case Spot _, Forward _ -> 0;
        };
    }

    /** Record patterns work with instanceof too, binding the parts directly. */
    public boolean isEvenSwap(FxProduct product) {
        return product instanceof Swap(Leg(_, long near, _), Leg(_, long far, _)) && near == -far;
    }

    /** Java 11 equivalent of {@link #isEvenSwap}, for comparison. */
    public boolean isEvenSwapJava11(FxProduct product) {
        if (product instanceof Swap) {
            Swap swap = (Swap) product;
            return swap.near().notional() == -swap.far().notional();
        }
        return false;
    }
}
