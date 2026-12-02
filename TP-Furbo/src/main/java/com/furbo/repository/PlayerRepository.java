package com.furbo.repository;

import com.furbo.adapter.dto.PlayerCatalogDTO;
import com.furbo.model.Player;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;

@Repository
public interface PlayerRepository extends JpaRepository<Player, Long>, JpaSpecificationExecutor<Player> {
    List<Player> findByExternalIdIn(Collection<Long> externalIds);

    @org.springframework.data.jpa.repository.Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT p FROM Player p WHERE p.id = :id")
    java.util.Optional<Player> findByIdWithLock(@Param("id") Long id);


    @Query(value = "SELECT new com.furbo.adapter.dto.PlayerCatalogDTO(p.id, p.name, p.position, p.team, p.league, " +
                   "(SELECT q.price FROM PlayerQuote q WHERE q.playerId = p.id AND q.calculatedAt <= :date ORDER BY q.calculatedAt DESC, q.id DESC LIMIT 1)) " +
                   "FROM Player p WHERE " +
                   "(:league = '' OR p.league = :league) AND " +
                   "(:position = '' OR p.position = :position) AND " +
                   "(:name = '' OR LOWER(p.name) LIKE LOWER(CONCAT('%', :name, '%'))) " +
                   "ORDER BY (SELECT q.price FROM PlayerQuote q WHERE q.playerId = p.id AND q.calculatedAt <= :date ORDER BY q.calculatedAt DESC, q.id DESC LIMIT 1) DESC NULLS LAST, p.id ASC",
           countQuery = "SELECT COUNT(p) FROM Player p WHERE " +
                        "(:league = '' OR p.league = :league) AND " +
                        "(:position = '' OR p.position = :position) AND " +
                        "(:name = '' OR LOWER(p.name) LIKE LOWER(CONCAT('%', :name, '%')))")
    Page<PlayerCatalogDTO> findPlayersCatalog(@Param("league") String league, 
                                             @Param("position") String position, 
                                             @Param("name") String name, 
                                             @Param("date") LocalDateTime date,
                                             Pageable pageable);

    @Query(value = "WITH ranked_quotes AS (" +
                   "  SELECT player_id, price, " +
                   "         ROW_NUMBER() OVER (PARTITION BY player_id ORDER BY calculated_at DESC, id DESC) as rn " +
                   "  FROM player_quote" +
                   "), " +
                   "latest_two AS (" +
                   "  SELECT player_id, " +
                   "         MAX(CASE WHEN rn = 1 THEN price END) as price, " +
                   "         MAX(CASE WHEN rn = 2 THEN price END) as previous_price " +
                   "  FROM ranked_quotes " +
                   "  WHERE rn <= 2 " +
                   "  GROUP BY player_id" +
                   ") " +
                   "SELECT p.id, p.name, p.position, p.team, p.league, q.price, q.previous_price " +
                   "FROM players p " +
                   "LEFT JOIN latest_two q ON q.player_id = p.id " +
                   "ORDER BY q.price DESC NULLS LAST, p.id ASC",
           nativeQuery = true)
    List<Object[]> findRankingSnapshotNative();
}
