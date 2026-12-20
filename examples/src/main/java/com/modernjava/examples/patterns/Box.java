package com.modernjava.examples.patterns;

/** A generic record, to show that type arguments are inferred in record patterns. */
public record Box<T>(T content) {

    public static String describe(Box<?> box) {
        return switch (box) {
            case Box(String s) -> "text: " + s;
            case Box(Integer i) when i > 100 -> "big number: " + i;
            case Box(Integer i) -> "number: " + i;
            case Box(var other) -> "something else: " + other;
        };
    }
}
