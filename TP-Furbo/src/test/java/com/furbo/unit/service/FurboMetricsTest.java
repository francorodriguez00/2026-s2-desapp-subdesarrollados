package com.furbo.unit.service;

import com.furbo.service.metrics.FurboMetrics;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;

public class FurboMetricsTest {

    private MeterRegistry registry;
    private FurboMetrics furboMetrics;

    @BeforeEach
    void setUp() {
        registry = new SimpleMeterRegistry();
        furboMetrics = new FurboMetrics(registry);
    }

    @Test
    void shouldRecordOrderCreatedAndTradeExecuted() {
        furboMetrics.recordOrderCreated("BUY", "MARKET");
        furboMetrics.recordTradeExecuted(BigDecimal.valueOf(150.50));
        furboMetrics.recordQuoteCreated("CONSISTENCY_DISCIPLINE");

        assertEquals(1.0, registry.get("furbo.orders.created").tag("side", "BUY").tag("type", "MARKET").counter().count());
        assertEquals(1.0, registry.get("furbo.trades.executed").counter().count());
        assertEquals(150.50, registry.get("furbo.trades.volume").summary().totalAmount());
        assertEquals(1.0, registry.get("furbo.quotes.created").tag("strategy", "CONSISTENCY_DISCIPLINE").counter().count());
    }

    @Test
    void shouldRecordRecalculationTimer() {
        String res = furboMetrics.recordRecalculation("MANUAL", () -> "OK");
        assertEquals("OK", res);
        assertEquals(1, registry.get("furbo.quotes.recalculation").tag("trigger", "MANUAL").timer().count());
    }
}
