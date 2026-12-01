package com.furbo.unit.service;

import com.furbo.config.QuoteHistorySeeder;
import com.furbo.model.PlayerQuote;
import com.furbo.model.enums.QuoteTrigger;
import com.furbo.repository.PlayerQuoteRepository;
import com.furbo.service.ranking.RankingSnapshotProvider;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class QuoteHistorySeederTest {

    @Mock
    private PlayerQuoteRepository quoteRepository;

    @Mock
    private RankingSnapshotProvider snapshotProvider;

    private QuoteHistorySeeder seeder;

    @BeforeEach
    void setUp() {
        seeder = new QuoteHistorySeeder(quoteRepository, snapshotProvider, 3, 42);
    }

    @Test
    void run_generaCotizacionesSemanalesCorrectamente() {
        PlayerQuote currentQuote = PlayerQuote.builder()
                .id(1L)
                .playerId(10L)
                .strategyCode("CONSISTENCY_DISCIPLINE")
                .strategyVersion(1)
                .strategyConfigId(1L)
                .score(BigDecimal.valueOf(7.5))
                .price(BigDecimal.valueOf(100.00))
                .calculatedAt(LocalDateTime.now())
                .trigger(QuoteTrigger.MANUAL)
                .build();

        when(quoteRepository.findAll()).thenReturn(List.of(currentQuote));
        when(quoteRepository.findFirstByPlayerIdOrderByCalculatedAtDescIdDesc(10L)).thenReturn(Optional.of(currentQuote));
        when(quoteRepository.findByPlayerIdAndCalculatedAtBetweenOrderByCalculatedAtAscIdAsc(eq(10L), any(), any()))
                .thenReturn(List.of());

        seeder.run();

        ArgumentCaptor<List<PlayerQuote>> captor = ArgumentCaptor.forClass(List.class);
        verify(quoteRepository).saveAll(captor.capture());
        List<PlayerQuote> saved = captor.getValue();

        assertEquals(3, saved.size());
        for (PlayerQuote q : saved) {
            assertEquals(10L, q.getPlayerId());
            assertNotNull(q.getPrice());
            assertTrue(q.getPrice().compareTo(BigDecimal.ZERO) > 0);
            assertEquals(2, q.getPrice().scale());
            assertNotNull(q.getCalculatedAt());
            assertEquals(QuoteTrigger.SCHEDULED, q.getTrigger());
        }

        verify(snapshotProvider).evict();
    }

    @Test
    void run_idempotencia_noDuplicaSiYaExistenCotizaciones() {
        PlayerQuote currentQuote = PlayerQuote.builder()
                .id(1L)
                .playerId(10L)
                .strategyCode("CONSISTENCY_DISCIPLINE")
                .strategyVersion(1)
                .strategyConfigId(1L)
                .score(BigDecimal.valueOf(7.5))
                .price(BigDecimal.valueOf(100.00))
                .calculatedAt(LocalDateTime.now())
                .trigger(QuoteTrigger.MANUAL)
                .build();

        when(quoteRepository.findAll()).thenReturn(List.of(currentQuote));
        when(quoteRepository.findFirstByPlayerIdOrderByCalculatedAtDescIdDesc(10L)).thenReturn(Optional.of(currentQuote));
        when(quoteRepository.findByPlayerIdAndCalculatedAtBetweenOrderByCalculatedAtAscIdAsc(eq(10L), any(), any()))
                .thenReturn(List.of(currentQuote));

        seeder.run();

        verify(quoteRepository, never()).saveAll(any());
        verify(snapshotProvider, never()).evict();
    }
}
