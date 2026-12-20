package com.modernjava.trading.quotes;

/** A connection to one trading venue. Calls block while waiting for the venue. */
public interface VenueClient {

    String name();

    Quote fetchQuote(String symbol) throws VenueException, InterruptedException;
}
