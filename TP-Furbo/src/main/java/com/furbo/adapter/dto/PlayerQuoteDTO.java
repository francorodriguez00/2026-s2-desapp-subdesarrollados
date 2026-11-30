package com.furbo.adapter.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record PlayerQuoteDTO(
    LocalDateTime calculatedAt,
    BigDecimal price,
    BigDecimal score,
    String strategyCode,
    Integer strategyVersion,
    String trigger
) {}
