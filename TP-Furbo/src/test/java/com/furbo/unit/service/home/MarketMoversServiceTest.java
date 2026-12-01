package com.furbo.unit.service.home;

import com.furbo.adapter.dto.MarketMoversDTO;
import com.furbo.config.HomeProperties;
import com.furbo.model.Order;
import com.furbo.model.Player;
import com.furbo.repository.OrderRepository;
import com.furbo.repository.PlayerRepository;
import com.furbo.repository.TradeRepository;
import com.furbo.service.UserService;
import com.furbo.service.home.MarketMoversService;
import com.furbo.service.ranking.RankingService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MarketMoversServiceTest {

    @Mock
    private OrderRepository orderRepository;

    @Mock
    private TradeRepository tradeRepository;

    @Mock
    private PlayerRepository playerRepository;

    @Mock
    private RankingService rankingService;

    @Mock
    private UserService userService;

    private HomeProperties homeProperties;
    private MarketMoversService marketMoversService;

    @BeforeEach
    void setUp() {
        homeProperties = new HomeProperties(5, new HomeProperties.Trends(7), new HomeProperties.Market(BigDecimal.valueOf(5), 7));
        marketMoversService = new MarketMoversService(orderRepository, tradeRepository, playerRepository, rankingService, userService, homeProperties);
    }

    @Test
    void getMarket_returnsEmptyWhenNoOrdersOrTrades() {
        when(userService.findUserIdByEmail(any())).thenReturn(1L);
        when(orderRepository.findOpenSellOrdersForOpportunities()).thenReturn(Collections.emptyList());
        when(tradeRepository.findTopTradedPlayersSince(any(), any())).thenReturn(Collections.emptyList());

        MarketMoversDTO dto = marketMoversService.getMarket("test@furbo.com");

        assertNotNull(dto);
        assertTrue(dto.opportunities().isEmpty());
        assertTrue(dto.mostTraded().isEmpty());
    }

    @Test
    void getMarket_filtersOwnOrdersAndThreshold() {
        when(userService.findUserIdByEmail(any())).thenReturn(1L);

        Order ownOrder = new Order();
        ownOrder.setId(10L);
        ownOrder.setUserId(1L);
        ownOrder.setPlayerId(100L);
        ownOrder.setSide(Order.OrderSide.SELL);
        ownOrder.setPrice(BigDecimal.valueOf(90));
        ownOrder.setQuantityRemaining(5);

        Order otherOrder = new Order();
        otherOrder.setId(11L);
        otherOrder.setUserId(2L);
        otherOrder.setPlayerId(100L);
        otherOrder.setSide(Order.OrderSide.SELL);
        otherOrder.setPrice(BigDecimal.valueOf(90)); // 10% discount from 100
        otherOrder.setQuantityRemaining(5);

        when(orderRepository.findOpenSellOrdersForOpportunities()).thenReturn(List.of(ownOrder, otherOrder));
        when(rankingService.getCurrentPrice(100L)).thenReturn(Optional.of(BigDecimal.valueOf(100)));
        when(playerRepository.findById(100L)).thenReturn(Optional.of(Player.builder().id(100L).name("Messi").team("Inter Miami").league("MLS").position("Forward").build()));
        when(tradeRepository.findTopTradedPlayersSince(any(), any())).thenReturn(Collections.emptyList());

        MarketMoversDTO dto = marketMoversService.getMarket("test@furbo.com");

        assertNotNull(dto);
        assertEquals(1, dto.opportunities().size());
        assertEquals("Messi", dto.opportunities().get(0).name());
        assertEquals(BigDecimal.valueOf(10.00).setScale(2), dto.opportunities().get(0).discountPercent());
        assertEquals(5, dto.opportunities().get(0).availableQuantity());
    }
}
