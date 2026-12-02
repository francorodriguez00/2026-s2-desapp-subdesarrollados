package com.furbo.adapter.dto;

import java.math.BigDecimal;

public record UsersMetricsDTO(
    long registeredUsers,
    long usersWithPositions,
    long depositsCount,
    BigDecimal depositsTotal
) {}
