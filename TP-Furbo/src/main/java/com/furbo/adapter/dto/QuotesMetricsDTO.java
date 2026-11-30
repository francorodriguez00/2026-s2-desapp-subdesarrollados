package com.furbo.adapter.dto;

import java.time.LocalDateTime;

public record QuotesMetricsDTO(
    String activeStrategyCode,
    Integer activeStrategyVersion,
    LocalDateTime lastCalculatedAt,
    long quotesTotal,
    long playersQuoted,
    long playersWithoutQuote
) {}
