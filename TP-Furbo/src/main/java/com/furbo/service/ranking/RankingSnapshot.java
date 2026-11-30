package com.furbo.service.ranking;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

public record RankingSnapshot(
        List<RankingEntry> entries,
        Map<Long, RankingEntry> byPlayerId,
        LocalDateTime builtAt,
        String version
) {}
