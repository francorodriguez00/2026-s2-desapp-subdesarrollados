package com.furbo.repository;

import com.furbo.model.Transaction;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import java.math.BigDecimal;
import java.util.List;

public interface TransactionRepository extends JpaRepository<Transaction, Long> {
    List<Transaction> findByBuyerIdOrSellerId(Long buyerId, Long sellerId);
    List<Transaction> findByBuyerIdAndPlayerId(Long buyerId, Long playerId);

    long countByOperationIdStartingWith(String prefix);

    @Query("SELECT SUM(t.unitPrice) FROM Transaction t WHERE t.operationId LIKE 'DEP-%'")
    BigDecimal sumDepositTotals();
}
