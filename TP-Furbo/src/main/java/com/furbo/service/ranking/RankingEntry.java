package com.furbo.service.ranking;

import java.math.BigDecimal;

public record RankingEntry(
        Long playerId,
        String name,
        String position,
        String team,
        String league,
        BigDecimal price,
        BigDecimal previousPrice
) {}
