package com.modernjava.trading.common;

import com.modernjava.trading.quotes.Quote;

import java.util.Objects;
import java.util.function.Function;

/**
 * The result of a venue call that may fail, as a value instead of an exception.
 *
 * <p>Java 11 style: one class with a nullable value, a nullable error and a flag, and
 * it only works for {@link Quote}. Fills and cancels need the same thing.
 */
public final class Outcome {

    private final Quote value;
    private final String error;

    private Outcome(Quote value, String error) {
        this.value = value;
        this.error = error;
    }

    public static Outcome success(Quote value) {
        return new Outcome(Objects.requireNonNull(value, "value"), null);
    }

    public static Outcome failure(String error) {
        return new Outcome(null, Objects.requireNonNull(error, "error"));
    }

    public boolean isSuccess() {
        return error == null;
    }

    public Quote getValue() {
        return value;
    }

    public String getError() {
        return error;
    }

    /** Transforms the value of a success. A failure stays as it is. */
    public Outcome map(Function<Quote, Quote> mapper) {
        return success(mapper.apply(value));
    }

    public Quote orElse(Quote fallback) {
        return isSuccess() ? value : fallback;
    }

    @Override
    public boolean equals(Object o) {
        if (!(o instanceof Outcome)) {
            return false;
        }
        Outcome other = (Outcome) o;
        return Objects.equals(value, other.value) && Objects.equals(error, other.error);
    }

    @Override
    public int hashCode() {
        return Objects.hash(value, error);
    }

    @Override
    public String toString() {
        return isSuccess() ? "Success[" + value + "]" : "Failure[" + error + "]";
    }
}
