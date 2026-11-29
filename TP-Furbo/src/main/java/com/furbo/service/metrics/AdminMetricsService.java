package com.furbo.service.metrics;

import com.furbo.adapter.dto.AdminMetricsDTO;
import com.furbo.adapter.dto.BusinessMetricsDTO;
import com.furbo.adapter.dto.TechnicalMetricsDTO;
import org.springframework.stereotype.Service;

import java.lang.management.ManagementFactory;
import java.lang.management.RuntimeMXBean;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;

@Service
public class AdminMetricsService {

    private final TechnicalMetricsService technicalMetricsService;
    private final BusinessMetricsService businessMetricsService;

    public AdminMetricsService(TechnicalMetricsService technicalMetricsService, BusinessMetricsService businessMetricsService) {
        this.technicalMetricsService = technicalMetricsService;
        this.businessMetricsService = businessMetricsService;
    }

    public AdminMetricsDTO getMetrics(int days) {
        LocalDateTime generatedAt = LocalDateTime.now();

        RuntimeMXBean rb = ManagementFactory.getRuntimeMXBean();
        long uptimeMs = rb.getUptime();
        long uptimeSeconds = uptimeMs / 1000;
        LocalDateTime startedAt = LocalDateTime.ofInstant(Instant.ofEpochMilli(rb.getStartTime()), ZoneId.systemDefault());

        TechnicalMetricsDTO technical = technicalMetricsService.getTechnicalMetrics();
        BusinessMetricsDTO business = businessMetricsService.getBusinessMetrics(days);

        return new AdminMetricsDTO(generatedAt, startedAt, uptimeSeconds, technical, business);
    }
}
