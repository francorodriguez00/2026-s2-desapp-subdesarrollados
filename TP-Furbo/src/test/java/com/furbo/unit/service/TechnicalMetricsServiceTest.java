package com.furbo.unit.service;

import com.furbo.adapter.dto.TechnicalMetricsDTO;
import com.furbo.service.metrics.TechnicalMetricsService;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Duration;

import static org.junit.jupiter.api.Assertions.*;

public class TechnicalMetricsServiceTest {

    private MeterRegistry meterRegistry;
    private TechnicalMetricsService technicalMetricsService;

    @BeforeEach
    void setUp() {
        meterRegistry = new SimpleMeterRegistry();
        technicalMetricsService = new TechnicalMetricsService(meterRegistry);
    }

    @Test
    void shouldReturnZerosWhenRegistryIsEmpty() {
        TechnicalMetricsDTO metrics = technicalMetricsService.getTechnicalMetrics();

        assertEquals(0, metrics.totalRequests());
        assertEquals(0, metrics.clientErrors());
        assertEquals(0, metrics.serverErrors());
        assertNull(metrics.avgLatencyMs());
        assertNull(metrics.p95LatencyMs());
        assertNull(metrics.maxLatencyMs());
        assertTrue(metrics.slowestEndpoints().isEmpty());
        assertTrue(metrics.topErrorEndpoints().isEmpty());
    }

    @Test
    void shouldCalculateMetricsAndExcludeActuator() {
        // Normal endpoint timer
        Timer normalTimer = Timer.builder("http.server.requests")
                .tag("method", "GET")
                .tag("uri", "/players")
                .tag("status", "200")
                .tag("outcome", "SUCCESS")
                .register(meterRegistry);
        normalTimer.record(Duration.ofMillis(100));
        normalTimer.record(Duration.ofMillis(200));

        // Actuator timer (should be excluded)
        Timer actuatorTimer = Timer.builder("http.server.requests")
                .tag("method", "GET")
                .tag("uri", "/actuator/prometheus")
                .tag("status", "200")
                .tag("outcome", "SUCCESS")
                .register(meterRegistry);
        actuatorTimer.record(Duration.ofMillis(50));

        // Client error timer
        Timer errorTimer = Timer.builder("http.server.requests")
                .tag("method", "POST")
                .tag("uri", "/auth/login")
                .tag("status", "400")
                .tag("outcome", "CLIENT_ERROR")
                .register(meterRegistry);
        errorTimer.record(Duration.ofMillis(300));

        TechnicalMetricsDTO metrics = technicalMetricsService.getTechnicalMetrics();

        assertEquals(3, metrics.totalRequests()); // 2 normal + 1 error (actuator excluded)
        assertEquals(1, metrics.clientErrors());
        assertEquals(0, metrics.serverErrors());
        assertEquals(33.33, metrics.clientErrorRate(), 0.01);
    }
}
