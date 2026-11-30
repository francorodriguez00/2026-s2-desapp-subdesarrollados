package com.furbo.unit.service.ranking;

import com.furbo.service.ranking.RankingCacheListener;
import com.furbo.service.ranking.RankingDesactualizadoEvent;
import com.furbo.service.ranking.RankingSnapshotProvider;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class RankingCacheListenerTest {

    @Mock
    private RankingSnapshotProvider snapshotProvider;

    @Mock
    private CacheManager cacheManager;

    @Mock
    private Cache weeklyTrendsCache;

    private RankingCacheListener listener;

    @BeforeEach
    void setUp() {
        listener = new RankingCacheListener(snapshotProvider, cacheManager);
    }

    @Test
    void handleRankingDesactualizado_evictsAndRefetchesSnapshot() {
        when(cacheManager.getCache("weeklyTrends")).thenReturn(weeklyTrendsCache);
        RankingDesactualizadoEvent event = new RankingDesactualizadoEvent();

        listener.handleRankingDesactualizado(event);

        verify(snapshotProvider, times(1)).evict();
        verify(snapshotProvider, times(1)).getSnapshot();
        verify(weeklyTrendsCache, times(1)).clear();
    }

    @Test
    void handleRankingDesactualizado_handlesExceptionGracefully() {
        doThrow(new RuntimeException("Cache error")).when(snapshotProvider).evict();
        RankingDesactualizadoEvent event = new RankingDesactualizadoEvent();

        assertDoesNotThrow(() -> listener.handleRankingDesactualizado(event));
    }
}
