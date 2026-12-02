package com.furbo.service.metrics;

import com.furbo.adapter.dto.AdminMetricsDTO;
import com.furbo.adapter.dto.BusinessMetricsDTO;
import com.furbo.adapter.dto.CacheMetricsDTO;
import com.furbo.adapter.dto.TechnicalMetricsDTO;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.FunctionCounter;
import org.springframework.cache.CacheManager;
import org.springframework.stereotype.Service;

import java.lang.management.ManagementFactory;
import java.lang.management.RuntimeMXBean;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;

@Service
public class AdminMetricsService {

    private final TechnicalMetricsService technicalMetricsService;
    private final BusinessMetricsService businessMetricsService;
    private final MeterRegistry meterRegistry;
    private final CacheManager cacheManager;

    public AdminMetricsService(TechnicalMetricsService technicalMetricsService, 
                                BusinessMetricsService businessMetricsService,
                                MeterRegistry meterRegistry,
                                CacheManager cacheManager) {
        this.technicalMetricsService = technicalMetricsService;
        this.businessMetricsService = businessMetricsService;
        this.meterRegistry = meterRegistry;
        this.cacheManager = cacheManager;
    }

    public AdminMetricsDTO getMetrics(int days) {
        LocalDateTime generatedAt = LocalDateTime.now();

        RuntimeMXBean rb = ManagementFactory.getRuntimeMXBean();
        long uptimeMs = rb.getUptime();
        long uptimeSeconds = uptimeMs / 1000;
        LocalDateTime startedAt = LocalDateTime.ofInstant(Instant.ofEpochMilli(rb.getStartTime()), ZoneId.systemDefault());

        TechnicalMetricsDTO technical = technicalMetricsService.getTechnicalMetrics();
        BusinessMetricsDTO business = businessMetricsService.getBusinessMetrics(days);
        List<CacheMetricsDTO> caches = getCacheMetrics();

        return new AdminMetricsDTO(generatedAt, startedAt, uptimeSeconds, technical, business, caches);
    }

    private List<CacheMetricsDTO> getCacheMetrics() {
        List<String> cacheNames = List.of("rankingSnapshot", "weeklyTrends", "marketMovers");
        return cacheNames.stream().map(name -> {
            long hits = 0;
            for (Counter c : meterRegistry.find("cache.gets").tag("cache", name).tag("result", "hit").counters()) {
                hits += (long) c.count();
            }
            for (FunctionCounter fc : meterRegistry.find("cache.gets").tag("cache", name).tag("result", "hit").functionCounters()) {
                hits += (long) fc.count();
            }

            long misses = 0;
            for (Counter c : meterRegistry.find("cache.gets").tag("cache", name).tag("result", "miss").counters()) {
                misses += (long) c.count();
            }
            for (FunctionCounter fc : meterRegistry.find("cache.gets").tag("cache", name).tag("result", "miss").functionCounters()) {
                misses += (long) fc.count();
            }

            long evictions = 0;
            for (Counter c : meterRegistry.find("cache.evictions").tag("cache", name).counters()) {
                evictions += (long) c.count();
            }
            for (FunctionCounter fc : meterRegistry.find("cache.evictions").tag("cache", name).functionCounters()) {
                evictions += (long) fc.count();
            }

            long size = meterRegistry.find("cache.size").tag("cache", name).gauges().stream()
                    .findFirst()
                    .map(g -> (long) g.value())
                    .orElse(0L);

            double totalGets = hits + misses;
            double hitRatePercent = totalGets > 0 ? Math.round((hits * 100.0 / totalGets) * 100.0) / 100.0 : 0.0;

            LocalDateTime snapshotBuiltAt = null;
            if ("rankingSnapshot".equals(name) && cacheManager != null) {
                org.springframework.cache.Cache cache = cacheManager.getCache("rankingSnapshot");
                if (cache != null) {
                    org.springframework.cache.Cache.ValueWrapper vw = cache.get("current");
                    if (vw != null && vw.get() instanceof com.furbo.service.ranking.RankingSnapshot snap) {
                        snapshotBuiltAt = snap.builtAt();
                    }
                }
            }

            return new CacheMetricsDTO(name, hits, misses, hitRatePercent, evictions, size, snapshotBuiltAt);
        }).toList();
    }
}
