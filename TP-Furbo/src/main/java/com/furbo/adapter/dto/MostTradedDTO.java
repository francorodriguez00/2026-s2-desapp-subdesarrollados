package com.furbo.adapter.dto;

import java.math.BigDecimal;

public record MostTradedDTO(
    Long playerId,
    String name,
    String team,
    String league,
    long trades,
    long tokensTraded,
    BigDecimal volume,
    BigDecimal currentPrice
) {}
