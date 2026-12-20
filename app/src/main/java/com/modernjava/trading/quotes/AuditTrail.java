package com.modernjava.trading.quotes;

import java.util.ArrayList;
import java.util.List;

/** Thread-safe record of venue calls, tagged with the request that caused them. */
public final class AuditTrail {

    private final List<String> entries = new ArrayList<>();

    /** Records one venue call. Reads the caller's identity from {@link RequestContext}. */
    public void record(String venue, String outcome) {
        RequestContext context = RequestContext.current();
        String entry = context.getCorrelationId() + " " + context.getTraderId() + " " + venue + " " + outcome;
        synchronized (entries) {
            entries.add(entry);
        }
    }

    public List<String> entries() {
        synchronized (entries) {
            return new ArrayList<>(entries);
        }
    }
}
