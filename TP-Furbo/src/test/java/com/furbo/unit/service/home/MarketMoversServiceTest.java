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

    @Test
    void getMarket_samePlayerDifferentPrices_returnsMultipleRows() {
        when(userService.findUserIdByEmail(any())).thenReturn(1L);

        Order order1 = new Order();
        order1.setId(1L);
        order1.setUserId(2L);
        order1.setPlayerId(100L);
        order1.setSide(Order.OrderSide.SELL);
        order1.setPrice(BigDecimal.valueOf(80)); // 20% discount
        order1.setQuantityRemaining(1);

        Order order2 = new Order();
        order2.setId(2L);
        order2.setUserId(2L);
        order2.setPlayerId(100L);
        order2.setSide(Order.OrderSide.SELL);
        order2.setPrice(BigDecimal.valueOf(90)); // 10% discount
        order2.setQuantityRemaining(1);

        when(orderRepository.findOpenSellOrdersForOpportunities()).thenReturn(List.of(order1, order2));
        when(rankingService.getCurrentPrice(100L)).thenReturn(Optional.of(BigDecimal.valueOf(100)));
        when(playerRepository.findById(100L)).thenReturn(Optional.of(Player.builder().id(100L).name("Messi").team("Inter Miami").league("MLS").position("Forward").build()));
        when(tradeRepository.findTopTradedPlayersSince(any(), any())).thenReturn(Collections.emptyList());

        MarketMoversDTO dto = marketMoversService.getMarket("test@furbo.com");

        assertNotNull(dto);
        assertEquals(2, dto.opportunities().size());
        assertEquals(BigDecimal.valueOf(80.00).setScale(2), dto.opportunities().get(0).askPrice());
        assertEquals(1, dto.opportunities().get(0).availableQuantity());
        assertEquals(BigDecimal.valueOf(90.00).setScale(2), dto.opportunities().get(1).askPrice());
        assertEquals(1, dto.opportunities().get(1).availableQuantity());
    }

    @Test
    void getMarket_samePlayerSamePriceDifferentQuantities_sumsQuantities() {
        when(userService.findUserIdByEmail(any())).thenReturn(1L);

        Order order1 = new Order();
        order1.setId(1L);
        order1.setUserId(2L);
        order1.setPlayerId(100L);
        order1.setSide(Order.OrderSide.SELL);
        order1.setPrice(BigDecimal.valueOf(90));
        order1.setQuantityRemaining(1);

        Order order2 = new Order();
        order2.setId(2L);
        order2.setUserId(2L);
        order2.setPlayerId(100L);
        order2.setSide(Order.OrderSide.SELL);
        order2.setPrice(BigDecimal.valueOf(90));
        order2.setQuantityRemaining(3);

        when(orderRepository.findOpenSellOrdersForOpportunities()).thenReturn(List.of(order1, order2));
        when(rankingService.getCurrentPrice(100L)).thenReturn(Optional.of(BigDecimal.valueOf(100)));
        when(playerRepository.findById(100L)).thenReturn(Optional.of(Player.builder().id(100L).name("Messi").team("Inter Miami").league("MLS").position("Forward").build()));
        when(tradeRepository.findTopTradedPlayersSince(any(), any())).thenReturn(Collections.emptyList());

        MarketMoversDTO dto = marketMoversService.getMarket("test@furbo.com");

        assertNotNull(dto);
        assertEquals(1, dto.opportunities().size());
        assertEquals(4, dto.opportunities().get(0).availableQuantity());
        assertEquals(BigDecimal.valueOf(90.00).setScale(2), dto.opportunities().get(0).askPrice());
    }

    @Test
    void getMarket_samePriceDifferentScale_groupsIntoSingleRow() {
        when(userService.findUserIdByEmail(any())).thenReturn(1L);

        Order order2 = new Order();
        order2.setId(2L);
        order2.setUserId(3L);
        order2.setPlayerId(100L);
        order2.setSide(Order.OrderSide.SELL);
        order2.setPrice(new BigDecimal("90.10"));
        order2.setQuantityRemaining(1);

        Order order3 = new Order();
        order3.setId(3L);
        order3.setUserId(4L);
        order3.setPlayerId(100L);
        order3.setSide(Order.OrderSide.SELL);
        order3.setPrice(new BigDecimal("90.1"));
        order3.setQuantityRemaining(1);

        when(orderRepository.findOpenSellOrdersForOpportunities()).thenReturn(List.of(order2, order3));
        when(rankingService.getCurrentPrice(100L)).thenReturn(Optional.of(BigDecimal.valueOf(100)));
        when(playerRepository.findById(100L)).thenReturn(Optional.of(Player.builder().id(100L).name("Messi").team("Inter Miami").league("MLS").position("Forward").build()));
        when(tradeRepository.findTopTradedPlayersSince(any(), any())).thenReturn(Collections.emptyList());

        MarketMoversDTO dto = marketMoversService.getMarket("test@furbo.com");

        assertNotNull(dto);
        assertEquals(1, dto.opportunities().size());
        assertEquals(2, dto.opportunities().get(0).availableQuantity());
    }

    @Test
    void getMarket_threePricesAndLimitN_respectsRowLimit() {
        homeProperties = new HomeProperties(2, new HomeProperties.Trends(7), new HomeProperties.Market(BigDecimal.valueOf(5), 7));
        marketMoversService = new MarketMoversService(orderRepository, tradeRepository, playerRepository, rankingService, userService, homeProperties);

        when(userService.findUserIdByEmail(any())).thenReturn(1L);

        Order order1 = new Order();
        order1.setId(1L);
        order1.setUserId(2L);
        order1.setPlayerId(100L);
        order1.setSide(Order.OrderSide.SELL);
        order1.setPrice(BigDecimal.valueOf(70)); // 30% discount
        order1.setQuantityRemaining(1);

        Order order2 = new Order();
        order2.setId(2L);
        order2.setUserId(2L);
        order2.setPlayerId(100L);
        order2.setSide(Order.OrderSide.SELL);
        order2.setPrice(BigDecimal.valueOf(80)); // 20% discount
        order2.setQuantityRemaining(1);

        Order order3 = new Order();
        order3.setId(3L);
        order3.setUserId(2L);
        order3.setPlayerId(100L);
        order3.setSide(Order.OrderSide.SELL);
        order3.setPrice(BigDecimal.valueOf(90)); // 10% discount
        order3.setQuantityRemaining(1);

        when(orderRepository.findOpenSellOrdersForOpportunities()).thenReturn(List.of(order1, order2, order3));
        when(rankingService.getCurrentPrice(100L)).thenReturn(Optional.of(BigDecimal.valueOf(100)));
        when(playerRepository.findById(100L)).thenReturn(Optional.of(Player.builder().id(100L).name("Messi").team("Inter Miami").league("MLS").position("Forward").build()));
        when(tradeRepository.findTopTradedPlayersSince(any(), any())).thenReturn(Collections.emptyList());

        MarketMoversDTO dto = marketMoversService.getMarket("test@furbo.com");

        assertNotNull(dto);
        assertEquals(2, dto.opportunities().size()); // topSize = 2 rows
        assertEquals(BigDecimal.valueOf(70.00).setScale(2), dto.opportunities().get(0).askPrice());
        assertEquals(BigDecimal.valueOf(80.00).setScale(2), dto.opportunities().get(1).askPrice());
    }

    @Test
    void getMarket_sortingTieBreakers_sortsCorrectly() {
        when(userService.findUserIdByEmail(any())).thenReturn(1L);

        // Player 100, Price 90 (Discount 10%, Qty 2)
        Order o1 = new Order(); o1.setId(1L); o1.setUserId(2L); o1.setPlayerId(100L); o1.setSide(Order.OrderSide.SELL); o1.setPrice(BigDecimal.valueOf(90)); o1.setQuantityRemaining(2);
        // Player 200, Price 90 (Discount 10%, Qty 5) -> higher quantity wins tie-breaker
        Order o2 = new Order(); o2.setId(2L); o2.setUserId(2L); o2.setPlayerId(200L); o2.setSide(Order.OrderSide.SELL); o2.setPrice(BigDecimal.valueOf(90)); o2.setQuantityRemaining(5);
        // Player 150, Price 90 (Discount 10%, Qty 5) -> lower playerId wins tie-breaker between 150 and 200 (if equal discount and equal quantity? Wait, qty 5 vs qty 2. 200 and 150 both qty 5, playerId 150 comes before 200)
        Order o3 = new Order(); o3.setId(3L); o3.setUserId(2L); o3.setPlayerId(150L); o3.setSide(Order.OrderSide.SELL); o3.setPrice(BigDecimal.valueOf(90)); o3.setQuantityRemaining(5);

        when(orderRepository.findOpenSellOrdersForOpportunities()).thenReturn(List.of(o1, o2, o3));
        when(rankingService.getCurrentPrice(any())).thenReturn(Optional.of(BigDecimal.valueOf(100)));
        when(playerRepository.findById(100L)).thenReturn(Optional.of(Player.builder().id(100L).name("P1").team("T1").league("MLS").position("FW").build()));
        when(playerRepository.findById(150L)).thenReturn(Optional.of(Player.builder().id(150L).name("P150").team("T1").league("MLS").position("FW").build()));
        when(playerRepository.findById(200L)).thenReturn(Optional.of(Player.builder().id(200L).name("P2").team("T2").league("MLS").position("FW").build()));
        when(tradeRepository.findTopTradedPlayersSince(any(), any())).thenReturn(Collections.emptyList());

        MarketMoversDTO dto = marketMoversService.getMarket("test@furbo.com");

        assertNotNull(dto);
        assertEquals(3, dto.opportunities().size());
        // Qty 5 comes before Qty 2. Between 150 (qty 5) and 200 (qty 5), playerId 150 comes first.
        assertEquals(150L, dto.opportunities().get(0).playerId());
        assertEquals(200L, dto.opportunities().get(1).playerId());
        assertEquals(100L, dto.opportunities().get(2).playerId());
    }

    @Test
    void getMarket_samePriceOneOrderFromAuthenticatedUser_filtersUserOrderOnly() {
        when(userService.findUserIdByEmail(any())).thenReturn(1L);

        Order ownOrder = new Order();
        ownOrder.setId(1L);
        ownOrder.setUserId(1L);
        ownOrder.setPlayerId(100L);
        ownOrder.setSide(Order.OrderSide.SELL);
        ownOrder.setPrice(BigDecimal.valueOf(90));
        ownOrder.setQuantityRemaining(3);

        Order otherOrder = new Order();
        otherOrder.setId(2L);
        otherOrder.setUserId(2L);
        otherOrder.setPlayerId(100L);
        otherOrder.setSide(Order.OrderSide.SELL);
        otherOrder.setPrice(BigDecimal.valueOf(90));
        otherOrder.setQuantityRemaining(2);

        when(orderRepository.findOpenSellOrdersForOpportunities()).thenReturn(List.of(ownOrder, otherOrder));
        when(rankingService.getCurrentPrice(100L)).thenReturn(Optional.of(BigDecimal.valueOf(100)));
        when(playerRepository.findById(100L)).thenReturn(Optional.of(Player.builder().id(100L).name("Messi").team("Inter Miami").league("MLS").position("Forward").build()));
        when(tradeRepository.findTopTradedPlayersSince(any(), any())).thenReturn(Collections.emptyList());

        MarketMoversDTO dto = marketMoversService.getMarket("test@furbo.com");

        assertNotNull(dto);
        assertEquals(1, dto.opportunities().size());
        assertEquals(2, dto.opportunities().get(0).availableQuantity());
    }

    @Test
    void getMarket_mostTradedSortingTieBreakers_sortsCorrectly() {
        when(userService.findUserIdByEmail(any())).thenReturn(1L);
        when(orderRepository.findOpenSellOrdersForOpportunities()).thenReturn(Collections.emptyList());

        Object[] r10 = new Object[]{10L, 1L, 80L, BigDecimal.valueOf(100)};
        Object[] r20 = new Object[]{20L, 8L, 8L, BigDecimal.valueOf(100)};
        Object[] r30 = new Object[]{30L, 2L, 80L, BigDecimal.valueOf(10)};
        Object[] r40 = new Object[]{40L, 2L, 80L, BigDecimal.valueOf(20)};
        Object[] r50 = new Object[]{50L, 2L, 80L, BigDecimal.valueOf(20)};

        when(tradeRepository.findTopTradedPlayersSince(any(), any())).thenReturn(List.of(r10, r20, r30, r40, r50));
        when(playerRepository.findById(any())).thenAnswer(inv -> {
            Long id = inv.getArgument(0);
            return Optional.of(Player.builder().id(id).name("P" + id).team("T").league("MLS").position("FW").build());
        });
        when(rankingService.getCurrentPrice(any())).thenAnswer(inv -> {
            Long id = inv.getArgument(0);
            if (id == 10L) return Optional.of(BigDecimal.valueOf(10));
            if (id == 20L) return Optional.of(BigDecimal.valueOf(10));
            if (id == 30L) return Optional.of(BigDecimal.valueOf(10));
            if (id == 40L) return Optional.of(BigDecimal.valueOf(20));
            if (id == 50L) return Optional.of(BigDecimal.valueOf(20));
            return Optional.of(BigDecimal.TEN);
        });

        MarketMoversDTO dto = marketMoversService.getMarket("test@furbo.com");

        assertNotNull(dto);
        assertEquals(5, dto.mostTraded().size());
        assertEquals(40L, dto.mostTraded().get(0).playerId());
        assertEquals(50L, dto.mostTraded().get(1).playerId());
        assertEquals(30L, dto.mostTraded().get(2).playerId());
        assertEquals(10L, dto.mostTraded().get(3).playerId());
        assertEquals(20L, dto.mostTraded().get(4).playerId());
    }
}
