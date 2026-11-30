package com.furbo.adapter.dto;

import java.time.LocalDateTime;
import java.util.List;

public record AdminMetricsDTO(
    LocalDateTime generatedAt,
    LocalDateTime startedAt,
    long uptimeSeconds,
    TechnicalMetricsDTO technical,
    BusinessMetricsDTO business,
    List<CacheMetricsDTO> caches
) {}
