package com.furbo.service.ranking;

import com.furbo.adapter.dto.PlayerCatalogDTO;
import com.furbo.adapter.dto.RankingItemDTO;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.*;

@Service
public class RankingService {

    private final RankingSnapshotProvider snapshotProvider;

    public RankingService(RankingSnapshotProvider snapshotProvider) {
        this.snapshotProvider = snapshotProvider;
    }

    public static BigDecimal calculateVariation(BigDecimal price, BigDecimal previousPrice) {
        if (price == null || previousPrice == null || previousPrice.compareTo(BigDecimal.ZERO) == 0) {
            return null;
        }
        return price.subtract(previousPrice)
                .divide(previousPrice, 4, RoundingMode.HALF_UP)
                .multiply(BigDecimal.valueOf(100))
                .setScale(2, RoundingMode.HALF_UP);
    }

    public Page<PlayerCatalogDTO> getCatalogPage(String league, String position, String name, Pageable pageable) {
        RankingSnapshot snapshot = snapshotProvider.getSnapshot();
        String leagueFilter = league != null ? league.trim() : "";
        String positionFilter = position != null ? position.trim() : "";
        String nameFilter = name != null ? name.trim().toLowerCase() : "";

        List<PlayerCatalogDTO> filtered = new ArrayList<>();
        for (RankingEntry entry : snapshot.entries()) {
            if (!leagueFilter.isEmpty() && !leagueFilter.equals(entry.league())) {
                continue;
            }
            if (!positionFilter.isEmpty() && !positionFilter.equals(entry.position())) {
                continue;
            }
            if (!nameFilter.isEmpty()) {
                if (entry.name() == null || !entry.name().toLowerCase().contains(nameFilter)) {
                    continue;
                }
            }
            BigDecimal var = calculateVariation(entry.price(), entry.previousPrice());
            filtered.add(new PlayerCatalogDTO(
                    entry.playerId(),
                    entry.name(),
                    entry.position(),
                    entry.team(),
                    entry.league(),
                    entry.price(),
                    entry.previousPrice(),
                    var
            ));
        }

        int start = (int) pageable.getOffset();
        int end = Math.min((start + pageable.getPageSize()), filtered.size());
        List<PlayerCatalogDTO> subList = start > filtered.size() ? Collections.emptyList() : filtered.subList(start, end);

        return new PageImpl<>(subList, pageable, filtered.size());
    }

    public Page<RankingItemDTO> getRanking(String league, String position, Pageable pageable) {
        RankingSnapshot snapshot = snapshotProvider.getSnapshot();
        String leagueFilter = league != null ? league.trim() : "";
        String positionFilter = position != null ? position.trim() : "";

        List<RankingItemDTO> allRanked = new ArrayList<>();
        int globalRank = 0;
        for (RankingEntry entry : snapshot.entries()) {
            if (entry.price() != null) {
                globalRank++;
                if (!leagueFilter.isEmpty() && !leagueFilter.equals(entry.league())) {
                    continue;
                }
                if (!positionFilter.isEmpty() && !positionFilter.equals(entry.position())) {
                    continue;
                }
                BigDecimal var = calculateVariation(entry.price(), entry.previousPrice());
                allRanked.add(new RankingItemDTO(
                        globalRank,
                        entry.playerId(),
                        entry.name(),
                        entry.team(),
                        entry.league(),
                        entry.position(),
                        entry.price(),
                        entry.previousPrice(),
                        var
                ));
            }
        }

        int start = (int) pageable.getOffset();
        int end = Math.min((start + pageable.getPageSize()), allRanked.size());
        List<RankingItemDTO> subList = start > allRanked.size() ? Collections.emptyList() : allRanked.subList(start, end);

        return new PageImpl<>(subList, pageable, allRanked.size());
    }

    public Optional<BigDecimal> getCurrentPrice(Long playerId) {
        RankingSnapshot snapshot = snapshotProvider.getSnapshot();
        RankingEntry entry = snapshot.byPlayerId().get(playerId);
        if (entry != null && entry.price() != null) {
            return Optional.of(entry.price());
        }
        return Optional.empty();
    }

    public String getVersion() {
        return snapshotProvider.getSnapshot().version();
    }
}
