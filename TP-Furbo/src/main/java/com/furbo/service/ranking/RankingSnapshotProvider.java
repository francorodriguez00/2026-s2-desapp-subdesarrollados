package com.furbo.service.ranking;

import com.furbo.repository.PlayerRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.*;

@Component
public class RankingSnapshotProvider {
    private static final Logger log = LoggerFactory.getLogger(RankingSnapshotProvider.class);
    private final PlayerRepository playerRepository;

    public RankingSnapshotProvider(PlayerRepository playerRepository) {
        this.playerRepository = playerRepository;
    }

    @Cacheable(cacheNames = "rankingSnapshot", key = "'current'")
    public RankingSnapshot getSnapshot() {
        long start = System.currentTimeMillis();
        List<Object[]> rows = playerRepository.findRankingSnapshotNative();
        List<RankingEntry> entries = new ArrayList<>();
        Map<Long, RankingEntry> byPlayerId = new LinkedHashMap<>();

        for (Object[] row : rows) {
            Long playerId = row[0] != null ? ((Number) row[0]).longValue() : null;
            if (playerId == null) continue;
            String name = (String) row[1];
            String position = (String) row[2];
            String team = (String) row[3];
            String league = (String) row[4];
            BigDecimal price = row[5] != null ? (BigDecimal) row[5] : null;
            BigDecimal previousPrice = row[6] != null ? (BigDecimal) row[6] : null;

            RankingEntry entry = new RankingEntry(playerId, name, position, team, league, price, previousPrice);
            entries.add(entry);
            byPlayerId.put(playerId, entry);
        }

        LocalDateTime builtAt = LocalDateTime.now();
        String version = String.valueOf(builtAt.atZone(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli());
        RankingSnapshot snapshot = new RankingSnapshot(Collections.unmodifiableList(entries), Collections.unmodifiableMap(byPlayerId), builtAt, version);
        long elapsed = System.currentTimeMillis() - start;
        log.info("RankingSnapshot armado. Jugadores: {}, Tiempo: {} ms", entries.size(), elapsed);
        return snapshot;
    }

    @CacheEvict(cacheNames = "rankingSnapshot", allEntries = true)
    public void evict() {
        log.info("RankingSnapshot cache evict ejecutado.");
    }
}
