package com.furbo.repository;

import com.furbo.model.User;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface UserRepository extends JpaRepository<User, Long> {
    Optional<User> findByEmail(String email);
    Optional<User> findByIsSuperuserTrue();

    @Query("SELECT COUNT(u) FROM User u WHERE u.isSuperuser = false OR u.isSuperuser IS NULL")
    long countByIsSuperuserNotTrueOrIsSuperuserIsNull();

    @Query("SELECT COUNT(DISTINCT u.id) FROM User u JOIN Portfolio p ON p.user = u JOIN PosicionPorJugador pos ON pos.portfolio = p WHERE (u.isSuperuser = false OR u.isSuperuser IS NULL) AND pos.cantidad > 0")
    long countUsersWithPositions();

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT u FROM User u WHERE u.id = :id")
    Optional<User> findByIdWithLock(@Param("id") Long id);
}
