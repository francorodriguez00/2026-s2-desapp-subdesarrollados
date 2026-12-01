package com.furbo.service.home;

import com.furbo.adapter.dto.TrendItemDTO;
import com.furbo.adapter.dto.WeeklyTrendsDTO;
import com.furbo.config.HomeProperties;
import com.furbo.model.StrategyConfig;
import com.furbo.model.StrategyConfigData;
import com.furbo.repository.PlayerQuoteRepository;
import com.furbo.repository.StrategyConfigRepository;
import com.furbo.service.ranking.RankingService;
import com.furbo.service.valuation.PlayerStatsSnapshot;
import com.furbo.service.valuation.PlayerStatsSource;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class WeeklyTrendsService {

    private final PlayerQuoteRepository playerQuoteRepository;
    private final StrategyConfigRepository strategyConfigRepository;
    private final PlayerStatsSource playerStatsSource;
    private final HomeProperties homeProperties;

    public WeeklyTrendsService(PlayerQuoteRepository playerQuoteRepository,
                               StrategyConfigRepository strategyConfigRepository,
                               PlayerStatsSource playerStatsSource,
                               HomeProperties homeProperties) {
        this.playerQuoteRepository = playerQuoteRepository;
        this.strategyConfigRepository = strategyConfigRepository;
        this.playerStatsSource = playerStatsSource;
        this.homeProperties = homeProperties;
    }

    @Cacheable(cacheNames = "weeklyTrends", key = "'trends'")
    public WeeklyTrendsDTO getTrends() {
        int refDays = homeProperties.trends().referenceDays();
        LocalDateTime refDateTime = LocalDateTime.now().minusDays(refDays);

        List<Object[]> rows = playerQuoteRepository.findTrendsDataNative(refDateTime);
        List<PlayerStatsSnapshot> allStats = playerStatsSource.findAll();
        Map<Long, Integer> minsMap = allStats.stream()
                .filter(s -> s.playerId() != null)
                .collect(Collectors.toMap(PlayerStatsSnapshot::playerId, s -> s.minsPlayed() != null ? s.minsPlayed() : 0, (existing, replacement) -> existing));

        List<StrategyConfig> configs = strategyConfigRepository.findAll();
        Map<Long, Integer> minMinutesMap = new HashMap<>();
        for (StrategyConfig cfg : configs) {
            StrategyConfigData data = cfg.getConfigJson();
            int minMins = (data != null && data.getMinMinutes() != null) ? data.getMinMinutes() : 0;
            minMinutesMap.put(cfg.getId(), minMins);
        }

        List<TrendItemDTO> allItems = new ArrayList<>();

        for (Object[] row : rows) {
            Long playerId = row[0] != null ? ((Number) row[0]).longValue() : null;
            if (playerId == null) continue;
            String name = (String) row[1];
            String team = (String) row[2];
            String league = (String) row[3];
            String position = (String) row[4];
            BigDecimal currentPrice = row[5] != null ? (BigDecimal) row[5] : null;
            BigDecimal currentScore = row[6] != null ? (BigDecimal) row[6] : null;
            LocalDateTime currentCalcAt = row[7] instanceof java.sql.Timestamp ts ? ts.toLocalDateTime() : null;
            BigDecimal previousPrice = row[8] != null ? (BigDecimal) row[8] : null;
            BigDecimal previousScore = row[9] != null ? (BigDecimal) row[9] : null;
            LocalDateTime referenceDate = row[10] instanceof java.sql.Timestamp ts ? ts.toLocalDateTime() : null;
            String strategyCode = (String) row[11];
            Integer strategyVersion = row[12] != null ? ((Number) row[12]).intValue() : null;
            Long strategyConfigId = row[13] != null ? ((Number) row[13]).longValue() : null;

            if (previousPrice == null || previousPrice.compareTo(BigDecimal.ZERO) == 0) {
                continue;
            }

            BigDecimal var = RankingService.calculateVariation(currentPrice, previousPrice);
            if (var == null || var.compareTo(BigDecimal.ZERO) == 0) {
                continue;
            }

            int minMins = strategyConfigId != null ? minMinutesMap.getOrDefault(strategyConfigId, 0) : 0;
            int playerMins = minsMap.getOrDefault(playerId, 0);
            if (playerMins < minMins) {
                continue;
            }

            TrendItemDTO item = new TrendItemDTO(
                    playerId,
                    name,
                    team,
                    league,
                    position,
                    currentPrice != null ? currentPrice.setScale(2, RoundingMode.HALF_UP) : null,
                    previousPrice.setScale(2, RoundingMode.HALF_UP),
                    var.setScale(2, RoundingMode.HALF_UP),
                    currentScore != null ? currentScore.setScale(4, RoundingMode.HALF_UP) : null,
                    previousScore != null ? previousScore.setScale(4, RoundingMode.HALF_UP) : null,
                    strategyCode,
                    strategyVersion,
                    referenceDate
            );
            allItems.add(item);
        }

        int topSize = homeProperties.topSize();

        List<TrendItemDTO> risers = allItems.stream()
                .filter(i -> i.variationPercent().compareTo(BigDecimal.ZERO) > 0)
                .sorted(Comparator.comparing(TrendItemDTO::variationPercent, Comparator.reverseOrder())
                        .thenComparing(TrendItemDTO::playerId))
                .limit(topSize)
                .collect(Collectors.toList());

        List<TrendItemDTO> fallers = allItems.stream()
                .filter(i -> i.variationPercent().compareTo(BigDecimal.ZERO) < 0)
                .sorted(Comparator.comparing(TrendItemDTO::variationPercent)
                        .thenComparing(TrendItemDTO::playerId))
                .limit(topSize)
                .collect(Collectors.toList());

        return new WeeklyTrendsDTO(LocalDateTime.now(), refDays, risers, fallers);
    }
}
