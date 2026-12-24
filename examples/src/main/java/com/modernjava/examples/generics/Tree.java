package com.modernjava.examples.generics;

import java.util.function.Function;
import java.util.function.ToLongFunction;

/** A generic sealed type: a binary tree of T, processed with record patterns. */
public sealed interface Tree<T> {

    record Leaf<T>(T value) implements Tree<T> {
    }

    record Node<T>(Tree<T> left, Tree<T> right) implements Tree<T> {
    }

    default <U> Tree<U> map(Function<? super T, ? extends U> mapper) {
        return switch (this) {
            case Leaf<T>(var value) -> new Leaf<>(mapper.apply(value));
            case Node<T>(var left, var right) -> new Node<>(left.map(mapper), right.map(mapper));
        };
    }

    default long sum(ToLongFunction<? super T> weight) {
        return switch (this) {
            case Leaf<T>(var value) -> weight.applyAsLong(value);
            case Node<T>(var left, var right) -> left.sum(weight) + right.sum(weight);
        };
    }

    /** Type arguments can be left off in a pattern: they are inferred from the switch's type. */
    static int depth(Tree<?> tree) {
        return switch (tree) {
            case Leaf<?> _ -> 1;
            case Node(var left, var right) -> 1 + Math.max(depth(left), depth(right));
        };
    }
}
