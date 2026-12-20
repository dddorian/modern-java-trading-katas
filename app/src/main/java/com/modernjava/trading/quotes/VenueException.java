package com.modernjava.trading.quotes;

/** A venue could not provide a quote. */
public class VenueException extends Exception {

    private static final long serialVersionUID = 1L;

    public VenueException(String message) {
        super(message);
    }
}
