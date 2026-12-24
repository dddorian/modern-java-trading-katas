package com.modernjava.examples.generics;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.function.IntFunction;

/** Generic methods, bounded type parameters, and working around erasure. */
public final class GenericMethods {

    private GenericMethods() {
    }

    /**
     * {@code T extends Comparable<? super T>} accepts types that inherit compareTo from a
     * supertype, such as java.sql.Timestamp, which is Comparable&lt;Date&gt;.
     */
    public static <T extends Comparable<? super T>> T max(Collection<? extends T> items) {
        T best = null;
        for (T item : items) {
            if (best == null || item.compareTo(best) > 0) {
                best = item;
            }
        }
        if (best == null) {
            throw new IllegalArgumentException("empty collection");
        }
        return best;
    }

    /** Several bounds: the first can be a class, the rest must be interfaces. */
    public static <T extends Number & Comparable<T>> T clamp(T value, T low, T high) {
        if (value.compareTo(low) < 0) {
            return low;
        }
        return value.compareTo(high) > 0 ? high : value;
    }

    /**
     * {@code new T[n]} doesn't compile, because T is erased. Ask the caller for an
     * array constructor instead, as Collection.toArray(IntFunction) does.
     */
    public static <T> T[] repeat(T value, int times, IntFunction<T[]> newArray) {
        T[] array = newArray.apply(times);
        for (int i = 0; i < times; i++) {
            array[i] = value;
        }
        return array;
    }

    /** Wildcard capture: a private generic helper gives the ? a name so we can write to the list. */
    public static void swap(List<?> list, int i, int j) {
        swapCaptured(list, i, j);
    }

    private static <T> void swapCaptured(List<T> list, int i, int j) {
        T tmp = list.get(i);
        list.set(i, list.get(j));
        list.set(j, tmp);
    }

    /** PECS: read from a producer of T ({@code extends}), write to a consumer of T ({@code super}). */
    public static <T> void copy(List<? extends T> source, List<? super T> target) {
        for (T item : source) {
            target.add(item);
        }
    }

    /** {@code ? extends Number} accepts List&lt;Integer&gt;, List&lt;Long&gt; and List&lt;BigDecimal&gt;. */
    public static double total(Collection<? extends Number> amounts) {
        double sum = 0;
        for (Number amount : amounts) {
            sum += amount.doubleValue();
        }
        return sum;
    }

    /** @SafeVarargs promises the method doesn't store into or expose the generic varargs array. */
    @SafeVarargs
    public static <T> List<T> listOf(T... items) {
        List<T> list = new ArrayList<>(items.length);
        for (T item : items) {
            list.add(item);
        }
        return list;
    }
}
