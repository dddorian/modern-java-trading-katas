package com.modernjava.trading.report;

import com.modernjava.trading.domain.Trade;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class TradeReportFormatterTest {

    private final TradeReportFormatter formatter = new TradeReportFormatter();

    @Test
    void rendersTradesAsJson() {
        List<Trade> trades = List.of(
                new Trade(1, "VOD.L", "B1", "S1", 100, 10),
                new Trade(2, "VOD.L", "B2", "S1", 101, 5));

        String expected = "{\n"
                + "  \"reportDate\": \"2026-12-18\",\n"
                + "  \"tradeCount\": 2,\n"
                + "  \"trades\": [\n"
                + "    {\"id\": 1, \"symbol\": \"VOD.L\", \"price\": 100, \"quantity\": 10},\n"
                + "    {\"id\": 2, \"symbol\": \"VOD.L\", \"price\": 101, \"quantity\": 5}\n"
                + "  ]\n"
                + "}\n";

        assertThat(formatter.toJson("2026-12-18", trades)).isEqualTo(expected);
    }

    @Test
    void rendersAnEmptyReport() {
        String expected = "{\n"
                + "  \"reportDate\": \"2026-12-18\",\n"
                + "  \"tradeCount\": 0,\n"
                + "  \"trades\": []\n"
                + "}\n";

        assertThat(formatter.toJson("2026-12-18", List.of())).isEqualTo(expected);
    }
}
