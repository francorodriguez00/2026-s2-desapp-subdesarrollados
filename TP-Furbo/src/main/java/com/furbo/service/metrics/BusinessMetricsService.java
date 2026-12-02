package com.furbo.service.metrics;

import com.furbo.adapter.dto.*;
import com.furbo.model.Order;
import com.furbo.model.Player;
import com.furbo.model.StrategyConfig;
import com.furbo.repository.*;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Service
public class BusinessMetricsService {

    private final UserRepository userRepository;
    private final TransactionRepository transactionRepository;
    private final TradeRepository tradeRepository;
    private final OrderRepository orderRepository;
    private final PosicionPorJugadorRepository posicionRepository;
    private final PlayerQuoteRepository quoteRepository;
    private final StrategyConfigRepository strategyConfigRepository;
    private final PlayerRepository playerRepository;

    public BusinessMetricsService(
            UserRepository userRepository,
            TransactionRepository transactionRepository,
            TradeRepository tradeRepository,
            OrderRepository orderRepository,
            PosicionPorJugadorRepository posicionRepository,
            PlayerQuoteRepository quoteRepository,
            StrategyConfigRepository strategyConfigRepository,
            PlayerRepository playerRepository) {
        this.userRepository = userRepository;
        this.transactionRepository = transactionRepository;
        this.tradeRepository = tradeRepository;
        this.orderRepository = orderRepository;
        this.posicionRepository = posicionRepository;
        this.quoteRepository = quoteRepository;
        this.strategyConfigRepository = strategyConfigRepository;
        this.playerRepository = playerRepository;
    }

    public BusinessMetricsDTO getBusinessMetrics(int periodDays) {
        // Users
        long registeredUsers = userRepository.countByIsSuperuserNotTrueOrIsSuperuserIsNull();
        long usersWithPositions = userRepository.countUsersWithPositions();
        long depositsCount = transactionRepository.countByOperationIdStartingWith("DEP-");
        BigDecimal depositsTotal = Optional.ofNullable(transactionRepository.sumDepositTotals())
                .orElse(BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP);

        UsersMetricsDTO usersDTO = new UsersMetricsDTO(registeredUsers, usersWithPositions, depositsCount, depositsTotal);

        // Market
        long tradesTotal = tradeRepository.count();
        BigDecimal volumeTotal = Optional.ofNullable(tradeRepository.sumVolumeTotal())
                .orElse(BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP);

        LocalDateTime since = LocalDateTime.now().minusDays(periodDays);
        long tradesInPeriod = tradeRepository.countByCreatedAtAfter(since);
        BigDecimal volumeInPeriod = Optional.ofNullable(tradeRepository.sumVolumeByCreatedAtAfter(since))
                .orElse(BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP);

        long openBuyOrders = orderRepository.countByStatusInAndSide(List.of(Order.OrderStatus.OPEN, Order.OrderStatus.PARTIAL), Order.OrderSide.BUY);
        long openSellOrders = orderRepository.countByStatusInAndSide(List.of(Order.OrderStatus.OPEN, Order.OrderStatus.PARTIAL), Order.OrderSide.SELL);

        List<Object[]> topRows = tradeRepository.findTopTradedPlayers(PageRequest.of(0, 5));
        List<TopTradedPlayerDTO> topTradedPlayers = new ArrayList<>();
        for (Object[] row : topRows) {
            Long playerId = (Long) row[0];
            long trades = ((Number) row[1]).longValue();
            long tokensTraded = row[2] != null ? ((Number) row[2]).longValue() : 0L;
            BigDecimal volume = row[3] != null ? ((BigDecimal) row[3]).setScale(2, RoundingMode.HALF_UP) : BigDecimal.ZERO;

            Player player = playerRepository.findById(playerId).orElse(null);
            String name = player != null ? player.getName() : "Unknown";
            String team = player != null ? player.getTeam() : "Unknown";

            topTradedPlayers.add(new TopTradedPlayerDTO(playerId, name, team, trades, tokensTraded, volume));
        }

        MarketMetricsDTO marketDTO = new MarketMetricsDTO(
                periodDays, tradesTotal, volumeTotal, tradesInPeriod, volumeInPeriod,
                openBuyOrders, openSellOrders, topTradedPlayers
        );

        // Tokens
        long playersCount = playerRepository.count();
        long tokensIssued = playersCount * 100;
        BigDecimal sumSuper = posicionRepository.sumCantidadSuperuser();
        long tokensSuperuser = sumSuper != null ? sumSuper.longValue() : 0L;
        BigDecimal sumUsers = posicionRepository.sumCantidadUsers();
        long tokensUsers = sumUsers != null ? sumUsers.longValue() : 0L;

        double usersSharePercent = tokensIssued > 0 ? round2((tokensUsers * 100.0) / tokensIssued) : 0.0;

        TokensMetricsDTO tokensDTO = new TokensMetricsDTO(playersCount, tokensIssued, tokensSuperuser, tokensUsers, usersSharePercent);

        // Quotes
        Optional<StrategyConfig> activeConfig = strategyConfigRepository.findByActiveTrue();
        String activeStrategyCode = activeConfig.map(StrategyConfig::getStrategyCode).orElse(null);
        Integer activeStrategyVersion = activeConfig.map(StrategyConfig::getVersion).orElse(null);
        LocalDateTime lastCalculatedAt = quoteRepository.findMaxCalculatedAt().orElse(null);
        long quotesTotal = quoteRepository.count();
        long playersQuoted = quoteRepository.countDistinctPlayerId();
        long playersWithoutQuote = Math.max(0, playersCount - playersQuoted);

        QuotesMetricsDTO quotesDTO = new QuotesMetricsDTO(
                activeStrategyCode, activeStrategyVersion, lastCalculatedAt, quotesTotal, playersQuoted, playersWithoutQuote
        );

        return new BusinessMetricsDTO(usersDTO, marketDTO, tokensDTO, quotesDTO);
    }

    private double round2(double val) {
        return Math.round(val * 100.0) / 100.0;
    }
}
