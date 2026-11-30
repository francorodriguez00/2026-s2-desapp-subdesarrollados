package com.furbo.adapter.dto;

public record TokensMetricsDTO(
    long players,
    long tokensIssued,
    long tokensSuperuser,
    long tokensUsers,
    double usersSharePercent
) {}
