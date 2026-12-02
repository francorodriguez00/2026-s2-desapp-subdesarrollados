package com.furbo.unit.service;

import com.furbo.adapter.dto.PortfolioResponseDTO;
import com.furbo.model.Player;
import com.furbo.model.Portfolio;
import com.furbo.model.PosicionPorJugador;
import com.furbo.model.User;
import com.furbo.repository.PlayerRepository;
import com.furbo.repository.PortfolioRepository;
import com.furbo.repository.TransactionRepository;
import com.furbo.repository.UserRepository;
import com.furbo.service.PortfolioService;
import com.furbo.service.PriceProvider;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PortfolioServiceTest {

    @Mock
    private PortfolioRepository portfolioRepository;
    @Mock
    private TransactionRepository transactionRepository;
    @Mock
    private UserRepository userRepository;
    @Mock
    private PlayerRepository playerRepository;
    @Mock
    private PriceProvider priceProvider;

    @InjectMocks
    private PortfolioService portfolioService;

    @Test
    void getPortfolioForUserEmail_calculatesExpectedValuesAndUsesBatchQueries() {
        String email = "user@furbo.com";
        User user = new User();
        user.setId(1L);
        user.setEmail(email);
        user.setBalance(new BigDecimal("500.00"));
        user.setName("Test User");

        Portfolio portfolio = new Portfolio();
        portfolio.setId(10L);
        portfolio.setUser(user);

        PosicionPorJugador pos1 = new PosicionPorJugador();
        pos1.setPlayerId(100L);
        pos1.setCantidad(5);

        PosicionPorJugador pos2 = new PosicionPorJugador();
        pos2.setPlayerId(200L);
        pos2.setCantidad(2);

        portfolio.setPosiciones(List.of(pos1, pos2));

        when(userRepository.findByEmail(email)).thenReturn(Optional.of(user));
        when(portfolioRepository.findByUser(user)).thenReturn(Optional.of(portfolio));

        Player player1 = Player.builder().id(100L).name("Messi").build();
        Player player2 = Player.builder().id(200L).name("Ronaldo").build();
        when(playerRepository.findAllById(anyList())).thenReturn(List.of(player1, player2));

        // Hand-calculated expected values:
        // Player 100: bought 2 tokens @ 10.00, then 3 tokens @ 20.00 -> total qty = 5, total amount = 20 + 60 = 80.00 -> avg price = 16.00
        // Player 200: bought 2 tokens @ 50.00 -> total qty = 2, total amount = 100.00 -> avg price = 50.00
        Object[] summary100 = new Object[]{100L, 5L, new BigDecimal("80.00")};
        Object[] summary200 = new Object[]{200L, 2L, new BigDecimal("100.00")};
        when(transactionRepository.getPurchaseSummariesByBuyerId(1L)).thenReturn(List.of(summary100, summary200));

        when(priceProvider.getCurrentPrice(100L)).thenReturn(new BigDecimal("20.00"));
        when(priceProvider.getCurrentPrice(200L)).thenReturn(new BigDecimal("60.00"));

        PortfolioResponseDTO response = portfolioService.getPortfolioForUserEmail(email);

        assertNotNull(response);
        assertEquals("Test User", response.getUserName());
        assertEquals(0, response.getSaldoDisponible().compareTo(new BigDecimal("500.00")));
        // Total invested = (20 * 5) + (60 * 2) = 100 + 120 = 220.00
        assertEquals(0, response.getTotalInvertido().compareTo(new BigDecimal("220.00")));

        assertEquals(2, response.getPosiciones().size());

        PortfolioResponseDTO.PositionDTO posDto1 = response.getPosiciones().get(0);
        assertEquals(100L, posDto1.getPlayerId());
        assertEquals("Messi", posDto1.getPlayerName());
        assertEquals(5, posDto1.getCantidad());
        assertEquals(0, posDto1.getPrecioPromedio().compareTo(new BigDecimal("16.00")));
        assertEquals(0, posDto1.getPrecioActual().compareTo(new BigDecimal("20.00")));
        assertEquals(0, posDto1.getValorTotal().compareTo(new BigDecimal("100.00")));

        PortfolioResponseDTO.PositionDTO posDto2 = response.getPosiciones().get(1);
        assertEquals(200L, posDto2.getPlayerId());
        assertEquals("Ronaldo", posDto2.getPlayerName());
        assertEquals(2, posDto2.getCantidad());
        assertEquals(0, posDto2.getPrecioPromedio().compareTo(new BigDecimal("50.00")));
        assertEquals(0, posDto2.getPrecioActual().compareTo(new BigDecimal("60.00")));
        assertEquals(0, posDto2.getValorTotal().compareTo(new BigDecimal("120.00")));

        // Verify batch methods were called exactly once regardless of number of positions
        verify(playerRepository, times(1)).findAllById(anyList());
        verify(transactionRepository, times(1)).getPurchaseSummariesByBuyerId(1L);
    }
}
