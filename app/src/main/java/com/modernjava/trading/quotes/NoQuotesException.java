package com.modernjava.trading.quotes;

/** No venue answered in time. */
public class NoQuotesException extends Exception {

    private static final long serialVersionUID = 1L;

    public NoQuotesException(String message) {
        super(message);
    }
}
