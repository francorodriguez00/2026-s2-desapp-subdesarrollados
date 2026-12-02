package com.furbo.unit.service.metrics;

import com.furbo.adapter.dto.*;
import com.furbo.service.metrics.AdminMetricsService;
import com.furbo.service.metrics.BusinessMetricsService;
import com.furbo.service.metrics.TechnicalMetricsService;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.cache.CacheManager;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Collections;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AdminMetricsServiceTest {

    @Mock
    private TechnicalMetricsService technicalMetricsService;

    @Mock
    private BusinessMetricsService businessMetricsService;

    @Mock
    private CacheManager cacheManager;

    private MeterRegistry meterRegistry;

    private AdminMetricsService adminMetricsService;

    @BeforeEach
    void setUp() {
        meterRegistry = new SimpleMeterRegistry();
        adminMetricsService = new AdminMetricsService(
                technicalMetricsService,
                businessMetricsService,
                meterRegistry,
                cacheManager
        );
    }

    @Test
    void getMetrics_returnsAggregatedMetrics() {
        TechnicalMetricsDTO tech = new TechnicalMetricsDTO(100L, 10L, 5L, 10.0, 5.0, 20.0, 50.0, 100.0, Collections.emptyList(), Collections.emptyList());
        UsersMetricsDTO users = new UsersMetricsDTO(10, 5, 2, BigDecimal.valueOf(100));
        MarketMetricsDTO market = new MarketMetricsDTO(7, 20, BigDecimal.valueOf(500), 5, BigDecimal.valueOf(100), 2, 1, Collections.emptyList());
        TokensMetricsDTO tokens = new TokensMetricsDTO(100, 10000, 5000, 5000, 50.0);
        QuotesMetricsDTO quotes = new QuotesMetricsDTO("STRATEGY", 1, LocalDateTime.now(), 100, 100, 0);
        BusinessMetricsDTO biz = new BusinessMetricsDTO(users, market, tokens, quotes);

        when(technicalMetricsService.getTechnicalMetrics()).thenReturn(tech);
        when(businessMetricsService.getBusinessMetrics(anyInt())).thenReturn(biz);

        AdminMetricsDTO metrics = adminMetricsService.getMetrics(7);

        assertNotNull(metrics);
        assertNotNull(metrics.generatedAt());
        assertNotNull(metrics.startedAt());
        assertTrue(metrics.uptimeSeconds() >= 0);
        assertEquals(tech, metrics.technical());
        assertEquals(biz, metrics.business());
        assertNotNull(metrics.caches());
        assertEquals(3, metrics.caches().size());
        assertEquals("rankingSnapshot", metrics.caches().get(0).name());
        assertEquals("weeklyTrends", metrics.caches().get(1).name());
        assertEquals("marketMovers", metrics.caches().get(2).name());
    }
}
