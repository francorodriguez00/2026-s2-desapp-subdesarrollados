package com.furbo.unit.service;

import com.furbo.adapter.dto.BusinessMetricsDTO;
import com.furbo.repository.*;
import com.furbo.service.metrics.BusinessMetricsService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Pageable;

import java.math.BigDecimal;
import java.util.Collections;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
public class BusinessMetricsServiceTest {

    @Mock private UserRepository userRepository;
    @Mock private TransactionRepository transactionRepository;
    @Mock private TradeRepository tradeRepository;
    @Mock private OrderRepository orderRepository;
    @Mock private PosicionPorJugadorRepository posicionRepository;
    @Mock private PlayerQuoteRepository quoteRepository;
    @Mock private StrategyConfigRepository strategyConfigRepository;
    @Mock private PlayerRepository playerRepository;

    private BusinessMetricsService businessMetricsService;

    @BeforeEach
    void setUp() {
        businessMetricsService = new BusinessMetricsService(
            userRepository, transactionRepository, tradeRepository,
            orderRepository, posicionRepository, quoteRepository,
            strategyConfigRepository, playerRepository
        );
    }

    @Test
    void shouldAssembleBusinessMetricsSuccessfully() {
        when(userRepository.countByIsSuperuserNotTrueOrIsSuperuserIsNull()).thenReturn(10L);
        when(userRepository.countUsersWithPositions()).thenReturn(5L);
        when(transactionRepository.countByOperationIdStartingWith("DEP-")).thenReturn(3L);
        when(transactionRepository.sumDepositTotals()).thenReturn(BigDecimal.valueOf(1500));

        when(tradeRepository.count()).thenReturn(20L);
        when(tradeRepository.sumVolumeTotal()).thenReturn(BigDecimal.valueOf(5000));
        when(tradeRepository.countByCreatedAtAfter(any())).thenReturn(5L);
        when(tradeRepository.sumVolumeByCreatedAtAfter(any())).thenReturn(BigDecimal.valueOf(1000));
        when(orderRepository.countByStatusInAndSide(any(), any())).thenReturn(2L);
        when(tradeRepository.findTopTradedPlayers(any(Pageable.class))).thenReturn(Collections.emptyList());

        when(playerRepository.count()).thenReturn(100L);
        when(posicionRepository.sumCantidadSuperuser()).thenReturn(BigDecimal.valueOf(9000));
        when(posicionRepository.sumCantidadUsers()).thenReturn(BigDecimal.valueOf(1000));

        when(strategyConfigRepository.findByActiveTrue()).thenReturn(Optional.empty());
        when(quoteRepository.findMaxCalculatedAt()).thenReturn(Optional.empty());
        when(quoteRepository.count()).thenReturn(50L);
        when(quoteRepository.countDistinctPlayerId()).thenReturn(40L);

        BusinessMetricsDTO dto = businessMetricsService.getBusinessMetrics(7);

        assertNotNull(dto);
        assertEquals(10L, dto.users().registeredUsers());
        assertEquals(20L, dto.market().tradesTotal());
        assertEquals(100L, dto.tokens().players());
        assertEquals(10000L, dto.tokens().tokensIssued());
        assertNull(dto.quotes().activeStrategyCode());
    }
}
