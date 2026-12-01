package com.furbo.repository;

import com.furbo.model.PlayerQuote;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface PlayerQuoteRepository extends JpaRepository<PlayerQuote, Long> {
    Optional<PlayerQuote> findFirstByPlayerIdOrderByCalculatedAtDescIdDesc(Long playerId);
    Page<PlayerQuote> findByPlayerIdOrderByCalculatedAtDescIdDesc(Long playerId, Pageable pageable);

    @Query("SELECT MAX(q.calculatedAt) FROM PlayerQuote q")
    Optional<LocalDateTime> findMaxCalculatedAt();

    @Query("SELECT COUNT(DISTINCT q.playerId) FROM PlayerQuote q")
    long countDistinctPlayerId();

    List<PlayerQuote> findByPlayerIdAndCalculatedAtBetweenOrderByCalculatedAtAscIdAsc(
        Long playerId, LocalDateTime from, LocalDateTime to
    );

    @Query(value = "WITH latest_q AS (" +
                   "  SELECT id, player_id, strategy_code, strategy_version, strategy_config_id, score, price, calculated_at, " +
                   "         ROW_NUMBER() OVER (PARTITION BY player_id ORDER BY calculated_at DESC, id DESC) as rn " +
                   "  FROM player_quote" +
                   "), " +
                   "curr AS (SELECT * FROM latest_q WHERE rn = 1), " +
                   "ref_q AS (" +
                   "  SELECT id, player_id, strategy_config_id, score, price, calculated_at, " +
                   "         ROW_NUMBER() OVER (PARTITION BY player_id ORDER BY calculated_at DESC, id DESC) as rn " +
                   "  FROM player_quote WHERE calculated_at <= :referenceDateTime" +
                   "), " +
                   "ref AS (SELECT * FROM ref_q WHERE rn = 1) " +
                   "SELECT p.id, p.name, p.team, p.league, p.position, " +
                   "       c.price, c.score, c.calculated_at, " +
                   "       r.price, r.score, r.calculated_at, " +
                   "       c.strategy_code, c.strategy_version, c.strategy_config_id " +
                   "FROM players p " +
                   "JOIN curr c ON c.player_id = p.id " +
                   "JOIN ref r ON r.player_id = p.id AND r.strategy_config_id = c.strategy_config_id",
           nativeQuery = true)
    List<Object[]> findTrendsDataNative(@org.springframework.data.repository.query.Param("referenceDateTime") LocalDateTime referenceDateTime);
}


