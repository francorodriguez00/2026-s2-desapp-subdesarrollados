package com.furbo.adapter.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public record MarketMoversDTO(
    LocalDateTime generatedAt,
    BigDecimal discountThresholdPercent,
    int periodDays,
    List<OpportunityDTO> opportunities,
    List<MostTradedDTO> mostTraded
) {}
