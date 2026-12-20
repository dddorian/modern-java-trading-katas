package com.modernjava.trading.report;

import com.modernjava.trading.domain.Trade;

import java.util.List;

/**
 * Renders trades as a JSON document for the end-of-day report.
 *
 * <p>Java 11 style: hand-built with string concatenation and escaped quotes.
 */
public final class TradeReportFormatter {

    public String toJson(String reportDate, List<Trade> trades) {
        StringBuilder json = new StringBuilder();
        json.append("{\n");
        json.append("  \"reportDate\": \"").append(reportDate).append("\",\n");
        json.append("  \"tradeCount\": ").append(trades.size()).append(",\n");
        json.append("  \"trades\": [");
        for (int i = 0; i < trades.size(); i++) {
            Trade trade = trades.get(i);
            json.append(i == 0 ? "\n" : ",\n");
            json.append("    {\"id\": ").append(trade.getTradeId())
                    .append(", \"symbol\": \"").append(trade.getSymbol()).append("\"")
                    .append(", \"price\": ").append(trade.getPriceTicks())
                    .append(", \"quantity\": ").append(trade.getQuantity())
                    .append("}");
        }
        json.append(trades.isEmpty() ? "]\n" : "\n  ]\n");
        json.append("}\n");
        return json.toString();
    }

    /**
     * The end-of-day email sent to a trader. See the exercise 5 tests for the format.
     */
    public String toEmail(String reportDate, String traderName, List<Trade> trades) {
        throw new UnsupportedOperationException("Exercise 5: not written yet");
    }
}
