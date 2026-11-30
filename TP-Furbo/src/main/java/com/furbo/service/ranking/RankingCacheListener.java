package com.furbo.service.ranking;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
public class RankingCacheListener {
    private static final Logger log = LoggerFactory.getLogger(RankingCacheListener.class);
    private final RankingSnapshotProvider snapshotProvider;

    public RankingCacheListener(RankingSnapshotProvider snapshotProvider) {
        this.snapshotProvider = snapshotProvider;
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    public void handleRankingDesactualizado(RankingDesactualizadoEvent event) {
        try {
            snapshotProvider.evict();
            snapshotProvider.getSnapshot();
            log.info("Ranking caché invalidado y recalentado exitosamente tras commit.");
        } catch (Exception e) {
            log.error("Error al recalentar el ranking caché tras evento: {}", e.getMessage(), e);
        }
    }
}
