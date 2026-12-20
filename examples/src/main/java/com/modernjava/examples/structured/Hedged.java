package com.modernjava.examples.structured;

import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.StructuredTaskScope;
import java.util.concurrent.StructuredTaskScope.Joiner;
import java.util.concurrent.StructuredTaskScope.Subtask;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Stream;

/** Two other joiner policies: first success wins, and a custom "first N successes". */
public final class Hedged {

    private Hedged() {
    }

    /** Asks every replica, returns the first answer, and cancels the rest. */
    public static <T> T firstOf(List<Callable<T>> replicas) throws InterruptedException {
        try (var scope = StructuredTaskScope.open(Joiner.<T>anySuccessfulResultOrThrow())) {
            replicas.forEach(scope::fork);
            return scope.join();
        }
    }

    /**
     * A custom Joiner: stop once {@code n} subtasks have succeeded. Returning true from
     * onComplete cancels the scope, which interrupts the subtasks still running.
     */
    public static final class FirstN<T> implements Joiner<T, List<T>> {
        private final int n;
        private final AtomicInteger successes = new AtomicInteger();
        private final java.util.Queue<T> results = new java.util.concurrent.ConcurrentLinkedQueue<>();

        public FirstN(int n) {
            this.n = n;
        }

        @Override
        public boolean onComplete(Subtask<? extends T> subtask) {
            if (subtask.state() == Subtask.State.SUCCESS && successes.incrementAndGet() <= n) {
                results.add(subtask.get());
            }
            return successes.get() >= n;
        }

        @Override
        public List<T> result() {
            return Stream.of(results.toArray()).map(this::cast).toList();
        }

        @SuppressWarnings("unchecked")
        private T cast(Object o) {
            return (T) o;
        }
    }

    public static <T> List<T> firstN(int n, List<Callable<T>> calls) throws InterruptedException {
        try (var scope = StructuredTaskScope.open(new FirstN<T>(n))) {
            calls.forEach(scope::fork);
            return scope.join();
        }
    }
}
