package com.furbo.adapter.dto;

import java.math.BigDecimal;
import java.util.List;

public record MarketMetricsDTO(
    int periodDays,
    long tradesTotal,
    BigDecimal volumeTotal,
    long tradesInPeriod,
    BigDecimal volumeInPeriod,
    long openBuyOrders,
    long openSellOrders,
    List<TopTradedPlayerDTO> topTradedPlayers
) {}
