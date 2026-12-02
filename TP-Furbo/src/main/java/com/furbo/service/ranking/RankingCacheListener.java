package com.furbo.service.ranking;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.cache.CacheManager;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
public class RankingCacheListener {
    private static final Logger log = LoggerFactory.getLogger(RankingCacheListener.class);
    private final RankingSnapshotProvider snapshotProvider;
    private final CacheManager cacheManager;

    public RankingCacheListener(RankingSnapshotProvider snapshotProvider, CacheManager cacheManager) {
        this.snapshotProvider = snapshotProvider;
        this.cacheManager = cacheManager;
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    public void handleRankingDesactualizado(RankingDesactualizadoEvent event) {
        try {
            snapshotProvider.evict();
            snapshotProvider.getSnapshot();
            if (cacheManager.getCache("weeklyTrends") != null) {
                cacheManager.getCache("weeklyTrends").clear();
            }
            log.info("Ranking caché y weeklyTrends caché invalidados exitosamente tras commit.");
        } catch (Exception e) {
            log.error("Error al invalidar cachés tras evento: {}", e.getMessage(), e);
        }
    }
}
