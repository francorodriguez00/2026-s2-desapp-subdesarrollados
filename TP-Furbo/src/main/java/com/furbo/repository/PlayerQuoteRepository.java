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
}


