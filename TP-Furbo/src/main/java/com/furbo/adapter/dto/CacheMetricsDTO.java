package com.furbo.adapter.dto;

import java.time.LocalDateTime;

public record CacheMetricsDTO(
    String name,
    long hits,
    long misses,
    double hitRatePercent,
    long evictions,
    long size,
    LocalDateTime snapshotBuiltAt
) {}
