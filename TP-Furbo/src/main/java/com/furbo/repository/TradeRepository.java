package com.furbo.repository;

import com.furbo.model.Trade;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface TradeRepository extends JpaRepository<Trade, Long> {
    List<Trade> findByPlayerIdOrderByCreatedAtDesc(Long playerId);

    Optional<Trade> findTopByPlayerIdOrderByCreatedAtDesc(Long playerId);

    @Query("SELECT SUM(t.price * t.quantity) FROM Trade t")
    BigDecimal sumVolumeTotal();

    long countByCreatedAtAfter(LocalDateTime since);

    @Query("SELECT SUM(t.price * t.quantity) FROM Trade t WHERE t.createdAt >= :since")
    BigDecimal sumVolumeByCreatedAtAfter(@Param("since") LocalDateTime since);

    @Query("SELECT t.playerId, COUNT(t), SUM(t.quantity), SUM(t.price * t.quantity) FROM Trade t GROUP BY t.playerId ORDER BY SUM(t.quantity) DESC, COUNT(t) DESC")
    List<Object[]> findTopTradedPlayers(Pageable pageable);

    @Query("SELECT t.playerId, COUNT(t), SUM(t.quantity), SUM(t.price * t.quantity) FROM Trade t WHERE t.createdAt >= :since GROUP BY t.playerId ORDER BY SUM(t.quantity) DESC, COUNT(t) DESC")
    List<Object[]> findTopTradedPlayersSince(@Param("since") LocalDateTime since, Pageable pageable);
}
