package com.furbo.adapter.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record TrendItemDTO(
    Long playerId,
    String name,
    String team,
    String league,
    String position,
    BigDecimal currentPrice,
    BigDecimal previousPrice,
    BigDecimal variationPercent,
    BigDecimal currentScore,
    BigDecimal previousScore,
    String strategyCode,
    Integer strategyVersion,
    LocalDateTime referenceDate
) {}
