package com.furbo.adapter.dto;

import java.math.BigDecimal;

public record RankingItemDTO(
        int rank,
        Long playerId,
        String name,
        String team,
        String league,
        String position,
        BigDecimal price,
        BigDecimal previousPrice,
        BigDecimal variationPercent
) {}
