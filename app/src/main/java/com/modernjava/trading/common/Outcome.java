package com.modernjava.trading.common;

import java.util.Objects;
import java.util.function.Function;

/**
 * The result of an operation that may fail, as a value instead of an exception.
 * Works for any value type: quotes, fills, cancels.
 *
 * @param <T> the type of a successful value
 */
public sealed interface Outcome<T> permits Outcome.Success, Outcome.Failure {

    record Success<T>(T value) implements Outcome<T> {
        public Success {
            Objects.requireNonNull(value, "value");
        }
    }

    record Failure<T>(String error) implements Outcome<T> {
        public Failure {
            Objects.requireNonNull(error, "error");
        }
    }

    static <T> Outcome<T> success(T value) {
        return new Success<>(value);
    }

    static <T> Outcome<T> failure(String error) {
        return new Failure<>(error);
    }

    default boolean isSuccess() {
        return this instanceof Success<T>;
    }

    /** Transforms the value of a success. A failure is passed on, and the mapper is not called. */
    default <U> Outcome<U> map(Function<? super T, ? extends U> mapper) {
        return switch (this) {
            case Success<T>(T value) -> success(mapper.apply(value));
            case Failure<T>(String error) -> failure(error);
        };
    }

    default T orElse(T fallback) {
        return switch (this) {
            case Success<T>(T value) -> value;
            case Failure<T> _ -> fallback;
        };
    }
}
