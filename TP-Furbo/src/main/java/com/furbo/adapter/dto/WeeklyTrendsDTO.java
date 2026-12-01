package com.furbo.adapter.dto;

import java.time.LocalDateTime;
import java.util.List;

public record WeeklyTrendsDTO(
    LocalDateTime generatedAt,
    int referenceDays,
    List<TrendItemDTO> risers,
    List<TrendItemDTO> fallers
) {}
