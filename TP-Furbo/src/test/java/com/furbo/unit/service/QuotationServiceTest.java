package com.furbo.unit.service;

import com.furbo.exceptions.BusinessRuleException;
import com.furbo.model.*;
import com.furbo.model.enums.QuoteTrigger;
import com.furbo.model.quoteStrategy.StrategyRegistry;
import com.furbo.model.quoteStrategy.ValuationStrategy;
import com.furbo.repository.PlayerQuoteRepository;
import com.furbo.repository.StrategyConfigRepository;
import com.furbo.service.QuotationService;
import com.furbo.service.metrics.FurboMetrics;
import com.furbo.service.valuation.PlayerStatsSnapshot;
import com.furbo.service.valuation.PlayerStatsSource;
import com.furbo.service.valuation.QuoteResult;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class QuotationServiceTest {

    @Mock
    private StrategyConfigRepository configRepository;
    @Mock
    private PlayerQuoteRepository quoteRepository;
    @Mock
    private PlayerStatsSource statsSource;
    @Mock
    private StrategyRegistry registry;
    @Mock
    private ValuationStrategy strategy;
    @Mock
    private FurboMetrics furboMetrics;
    @Mock
    private org.springframework.context.ApplicationEventPublisher eventPublisher;

    @InjectMocks
    private QuotationService quotationService;

    @Test
    void recalculateAll_handlesNullPlayerIdSnapshotGracefully() {
        StrategyConfig config = StrategyConfig.builder()
                .id(1L)
                .strategyCode("TEST")
                .version(1)
                .active(true)
                .build();

        when(configRepository.findByActiveTrue()).thenReturn(Optional.of(config));
        when(registry.get("TEST")).thenReturn(strategy);
        when(furboMetrics.recordRecalculation(anyString(), any())).thenAnswer(inv -> ((java.util.function.Supplier<?>) inv.getArgument(1)).get());

        PlayerStatsSnapshot nullIdSnapshot = new PlayerStatsSnapshot(
                null, "FW", 10, 500, 1, 1, 0, 0, 0, 7.0, 80.0,
                1.0, 1.0, 1.0, 1.0, 1.0, 1.0, 1.0, 1.0, 1.0, 1.0, 1.0, 1.0, 1.0, 1.0, 1.0, 1.0,
                LocalDateTime.now()
        );

        PlayerStatsSnapshot validSnapshot = new PlayerStatsSnapshot(
                100L, "FW", 10, 500, 1, 1, 0, 0, 0, 7.0, 80.0,
                1.0, 1.0, 1.0, 1.0, 1.0, 1.0, 1.0, 1.0, 1.0, 1.0, 1.0, 1.0, 1.0, 1.0, 1.0, 1.0,
                LocalDateTime.now()
        );

        when(statsSource.findAll()).thenReturn(List.of(nullIdSnapshot, validSnapshot));
        when(strategy.evaluate(eq(validSnapshot), any())).thenReturn(new QuoteResult(java.math.BigDecimal.TEN, new java.math.BigDecimal("1000.00"), null));

        quotationService.recalculateAll(QuoteTrigger.MANUAL);

        verify(quoteRepository, times(1)).save(any(PlayerQuote.class));
    }

    @Test
    void recalculateAll_noActiveStrategy_throwsBusinessRuleException() {
        when(configRepository.findByActiveTrue()).thenReturn(Optional.empty());
        when(furboMetrics.recordRecalculation(anyString(), any())).thenAnswer(inv -> ((java.util.function.Supplier<?>) inv.getArgument(1)).get());

        assertThrows(BusinessRuleException.class, () -> quotationService.recalculateAll(QuoteTrigger.MANUAL));
    }

    @Test
    void recalculateAll_strategyEvaluateNull_skipsQuote() {
        StrategyConfig config = StrategyConfig.builder()
                .id(1L)
                .strategyCode("TEST")
                .version(1)
                .active(true)
                .build();

        when(configRepository.findByActiveTrue()).thenReturn(Optional.of(config));
        when(registry.get("TEST")).thenReturn(strategy);
        when(furboMetrics.recordRecalculation(anyString(), any())).thenAnswer(inv -> ((java.util.function.Supplier<?>) inv.getArgument(1)).get());

        PlayerStatsSnapshot snapshot = new PlayerStatsSnapshot(
                100L, "FW", 10, 500, 1, 1, 0, 0, 0, 7.0, 80.0,
                1.0, 1.0, 1.0, 1.0, 1.0, 1.0, 1.0, 1.0, 1.0, 1.0, 1.0, 1.0, 1.0, 1.0, 1.0, 1.0,
                LocalDateTime.now()
        );

        when(statsSource.findAll()).thenReturn(List.of(snapshot));
        when(strategy.evaluate(eq(snapshot), any())).thenReturn(null);

        QuotationService.RecalculateResult result = quotationService.recalculateAll(QuoteTrigger.MANUAL);

        assertEquals(0, result.quotedCount());
        verify(quoteRepository, never()).save(any(PlayerQuote.class));
    }

    @Test
    void activate_success() {
        StrategyConfig activeConfig = StrategyConfig.builder().id(1L).active(true).build();
        StrategyConfig targetConfig = StrategyConfig.builder().id(2L).active(false).build();

        when(configRepository.findByActiveTrue()).thenReturn(Optional.of(activeConfig));
        when(configRepository.findByStrategyCodeAndVersion("TEST", 2)).thenReturn(Optional.of(targetConfig));

        quotationService.activate("TEST", 2);

        assertFalse(activeConfig.getActive());
        assertTrue(targetConfig.getActive());
        verify(configRepository, times(2)).save(any(StrategyConfig.class));
    }

    @Test
    void activate_versionNotFound_throwsIllegalArgumentException() {
        when(configRepository.findByActiveTrue()).thenReturn(Optional.empty());
        when(configRepository.findByStrategyCodeAndVersion("TEST", 99)).thenReturn(Optional.empty());

        assertThrows(IllegalArgumentException.class, () -> quotationService.activate("TEST", 99));
    }

    @Test
    void createNewVersion_success() {
        StrategyConfig lastConfig = StrategyConfig.builder().strategyCode("TEST").version(1).build();
        StrategyConfig activeConfig = StrategyConfig.builder().id(1L).active(true).build();

        when(configRepository.findTopByStrategyCodeOrderByVersionDesc("TEST")).thenReturn(Optional.of(lastConfig));
        when(configRepository.findByActiveTrue()).thenReturn(Optional.of(activeConfig));

        quotationService.createNewVersion("TEST", new StrategyConfigData());

        assertFalse(activeConfig.getActive());
        verify(configRepository, times(2)).save(any(StrategyConfig.class));
    }

    @Test
    void createNewVersion_strategyNotFound_throwsIllegalArgumentException() {
        when(configRepository.findTopByStrategyCodeOrderByVersionDesc("UNKNOWN")).thenReturn(Optional.empty());

        assertThrows(IllegalArgumentException.class, () -> quotationService.createNewVersion("UNKNOWN", new StrategyConfigData()));
    }

    @Test
    void activateLatest_success() {
        StrategyConfig latestConfig = StrategyConfig.builder().strategyCode("TEST").version(2).active(false).build();

        when(configRepository.findTopByStrategyCodeOrderByVersionDesc("TEST")).thenReturn(Optional.of(latestConfig));
        when(configRepository.findByActiveTrue()).thenReturn(Optional.empty());
        when(configRepository.findByStrategyCodeAndVersion("TEST", 2)).thenReturn(Optional.of(latestConfig));

        quotationService.activateLatest("TEST");

        assertTrue(latestConfig.getActive());
        verify(configRepository, times(1)).save(any(StrategyConfig.class));
    }

    @Test
    void activateLatest_notFound_throwsIllegalArgumentException() {
        when(configRepository.findTopByStrategyCodeOrderByVersionDesc("UNKNOWN")).thenReturn(Optional.empty());

        assertThrows(IllegalArgumentException.class, () -> quotationService.activateLatest("UNKNOWN"));
    }

    @Test
    void listAllConfigs_returnsList() {
        List<StrategyConfig> configs = List.of(StrategyConfig.builder().strategyCode("TEST").build());
        when(configRepository.findAll()).thenReturn(configs);

        List<StrategyConfig> result = quotationService.listAllConfigs();

        assertEquals(1, result.size());
        verify(configRepository).findAll();
    }
}
