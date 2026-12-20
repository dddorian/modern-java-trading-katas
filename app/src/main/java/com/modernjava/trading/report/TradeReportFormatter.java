package com.modernjava.trading.report;

import com.modernjava.trading.domain.Trade;

import java.util.List;
import java.util.stream.Collectors;

/** Renders trades for the end-of-day report and email, using text block templates. */
public final class TradeReportFormatter {

    private static final String JSON_TEMPLATE = """
            {
              "reportDate": "%s",
              "tradeCount": %d,
              "trades": [%s]
            }
            """;

    private static final String JSON_TRADE = """
            {"id": %d, "symbol": "%s", "price": %d, "quantity": %d}""";

    private static final String EMAIL_HEADER = """
            Subject: End-of-day trades, %s

            Hi %s,

            """;

    private static final String EMAIL_TOTALS = """

            Total quantity: %d
            Total notional: %d ticks
            """;

    private static final String EMAIL_FOOTER = """

            This is an automated message from the trading desk.
            """;

    public String toJson(String reportDate, List<Trade> trades) {
        String body = trades.isEmpty() ? "" : trades.stream()
                .map(t -> "    " + JSON_TRADE.formatted(t.tradeId(), t.symbol(), t.priceTicks(), t.quantity()))
                .collect(Collectors.joining(",\n", "\n", "\n  "));
        return JSON_TEMPLATE.formatted(reportDate, trades.size(), body);
    }

    /** The end-of-day email sent to a trader. */
    public String toEmail(String reportDate, String traderName, List<Trade> trades) {
        StringBuilder email = new StringBuilder(EMAIL_HEADER.formatted(reportDate, traderName));
        if (trades.isEmpty()) {
            email.append("There were no trades today.\n");
        } else {
            email.append("There were %d trades today:\n\n".formatted(trades.size()));
            int symbolWidth = trades.stream().mapToInt(t -> t.symbol().length()).max().orElse(0);
            String line = "  #%d  %-" + symbolWidth + "s  %d @ %d\n";
            long totalQuantity = 0;
            long totalNotional = 0;
            for (Trade trade : trades) {
                email.append(line.formatted(trade.tradeId(), trade.symbol(), trade.quantity(), trade.priceTicks()));
                totalQuantity += trade.quantity();
                totalNotional += trade.quantity() * trade.priceTicks();
            }
            email.append(EMAIL_TOTALS.formatted(totalQuantity, totalNotional));
        }
        return email.append(EMAIL_FOOTER).toString();
    }
}
