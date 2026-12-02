package com.furbo.adapter.dto;

import java.math.BigDecimal;

public record OpportunityDTO(
    Long playerId,
    String name,
    String team,
    String league,
    BigDecimal currentPrice,
    BigDecimal askPrice,
    BigDecimal discountPercent,
    int availableQuantity
) {}
