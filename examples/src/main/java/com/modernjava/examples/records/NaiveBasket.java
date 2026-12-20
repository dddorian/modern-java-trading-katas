package com.modernjava.examples.records;

import java.util.List;

/** The same as {@link Basket} but without the defensive copy. Do not do this. */
public record NaiveBasket(String name, List<String> symbols) {
}
