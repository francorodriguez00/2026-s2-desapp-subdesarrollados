package com.furbo.adapter.dto;

import java.time.LocalDateTime;

public record AdminMetricsDTO(
    LocalDateTime generatedAt,
    LocalDateTime startedAt,
    long uptimeSeconds,
    TechnicalMetricsDTO technical,
    BusinessMetricsDTO business
) {}
