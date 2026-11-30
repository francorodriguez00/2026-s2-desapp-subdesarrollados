package com.furbo.unit.service.ranking;

import com.furbo.service.ranking.RankingCacheListener;
import com.furbo.service.ranking.RankingDesactualizadoEvent;
import com.furbo.service.ranking.RankingSnapshotProvider;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class RankingCacheListenerTest {

    @Mock
    private RankingSnapshotProvider snapshotProvider;

    private RankingCacheListener listener;

    @BeforeEach
    void setUp() {
        listener = new RankingCacheListener(snapshotProvider);
    }

    @Test
    void handleRankingDesactualizado_evictsAndRefetchesSnapshot() {
        RankingDesactualizadoEvent event = new RankingDesactualizadoEvent();

        listener.handleRankingDesactualizado(event);

        verify(snapshotProvider, times(1)).evict();
        verify(snapshotProvider, times(1)).getSnapshot();
    }

    @Test
    void handleRankingDesactualizado_handlesExceptionGracefully() {
        doThrow(new RuntimeException("Cache error")).when(snapshotProvider).evict();
        RankingDesactualizadoEvent event = new RankingDesactualizadoEvent();

        assertDoesNotThrow(() -> listener.handleRankingDesactualizado(event));
    }
}
