package com.furbo.adapter.dto;

import java.math.BigDecimal;

public record TopTradedPlayerDTO(
    Long playerId,
    String name,
    String team,
    long trades,
    long tokensTraded,
    BigDecimal volume
) {}
