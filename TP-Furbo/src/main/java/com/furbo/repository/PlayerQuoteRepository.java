package com.furbo.repository;

import com.furbo.model.PlayerQuote;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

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

    @Query("SELECT q FROM PlayerQuote q WHERE q.playerId = :playerId " +
           "AND (:from IS NULL OR q.calculatedAt >= :from) " +
           "AND (:to IS NULL OR q.calculatedAt <= :to) " +
           "ORDER BY q.calculatedAt ASC")
    List<PlayerQuote> findByPlayerIdAndDateRangeOrderByCalculatedAtAsc(@Param("playerId") Long playerId,
                                                                       @Param("from") LocalDateTime from,
                                                                       @Param("to") LocalDateTime to);
}

