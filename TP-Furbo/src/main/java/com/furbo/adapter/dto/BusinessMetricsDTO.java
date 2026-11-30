package com.furbo.adapter.dto;

public record BusinessMetricsDTO(
    UsersMetricsDTO users,
    MarketMetricsDTO market,
    TokensMetricsDTO tokens,
    QuotesMetricsDTO quotes
) {}
