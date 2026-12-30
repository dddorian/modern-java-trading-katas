package com.modernjava.benchmarks;

import org.openjdk.jmh.annotations.Benchmark;
import org.openjdk.jmh.annotations.BenchmarkMode;
import org.openjdk.jmh.annotations.Fork;
import org.openjdk.jmh.annotations.Measurement;
import org.openjdk.jmh.annotations.Mode;
import org.openjdk.jmh.annotations.OperationsPerInvocation;
import org.openjdk.jmh.annotations.OutputTimeUnit;
import org.openjdk.jmh.annotations.Param;
import org.openjdk.jmh.annotations.Scope;
import org.openjdk.jmh.annotations.Setup;
import org.openjdk.jmh.annotations.State;
import org.openjdk.jmh.annotations.Warmup;

import java.util.SplittableRandom;
import java.util.concurrent.TimeUnit;

/**
 * Three ways to handle a closed set of event types: a pattern-matching switch over a
 * sealed interface, a Java 11 instanceof chain, and a polymorphic method.
 *
 * <p>{@code types} controls how many event types appear in the stream. With one type
 * every call site is monomorphic; with four the JIT can no longer inline a single target.
 */
@State(Scope.Benchmark)
@BenchmarkMode(Mode.AverageTime)
@OutputTimeUnit(TimeUnit.NANOSECONDS)
@Warmup(iterations = 3, time = 1)
@Measurement(iterations = 5, time = 1)
@Fork(value = 1, jvmArgsAppend = "--enable-preview")
public class DispatchBenchmark {

    sealed interface Event {
        long weight();
    }

    record Accepted(long quantity) implements Event {
        public long weight() {
            return quantity;
        }
    }

    record Rejected(int code) implements Event {
        public long weight() {
            return code;
        }
    }

    record Traded(long price, long quantity) implements Event {
        public long weight() {
            return price * quantity;
        }
    }

    record Cancelled(long remaining) implements Event {
        public long weight() {
            return -remaining;
        }
    }

    private static final int EVENTS = 1024;

    @Param({"1", "4"})
    int types;

    private Event[] events;

    @Setup
    public void setUp() {
        SplittableRandom random = new SplittableRandom(42);
        events = new Event[EVENTS];
        for (int i = 0; i < EVENTS; i++) {
            events[i] = switch (random.nextInt(types)) {
                case 0 -> new Traded(random.nextLong(100, 200), random.nextLong(1, 10));
                case 1 -> new Accepted(random.nextLong(1, 10));
                case 2 -> new Rejected(random.nextInt(1, 5));
                default -> new Cancelled(random.nextLong(1, 10));
            };
        }
    }

    @Benchmark
    @OperationsPerInvocation(EVENTS)
    public long patternSwitch() {
        long total = 0;
        for (Event event : events) {
            total += switch (event) {
                case Accepted(var quantity) -> quantity;
                case Rejected(var code) -> code;
                case Traded(var price, var quantity) -> price * quantity;
                case Cancelled(var remaining) -> -remaining;
            };
        }
        return total;
    }

    @Benchmark
    @OperationsPerInvocation(EVENTS)
    public long instanceofChain() {
        long total = 0;
        for (Event event : events) {
            if (event instanceof Accepted) {
                total += ((Accepted) event).quantity();
            } else if (event instanceof Rejected) {
                total += ((Rejected) event).code();
            } else if (event instanceof Traded) {
                Traded traded = (Traded) event;
                total += traded.price() * traded.quantity();
            } else if (event instanceof Cancelled) {
                total -= ((Cancelled) event).remaining();
            }
        }
        return total;
    }

    @Benchmark
    @OperationsPerInvocation(EVENTS)
    public long polymorphicMethod() {
        long total = 0;
        for (Event event : events) {
            total += event.weight();
        }
        return total;
    }
}
