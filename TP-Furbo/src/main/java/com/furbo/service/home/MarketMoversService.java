package com.furbo.service.home;

import com.furbo.adapter.dto.MostTradedDTO;
import com.furbo.adapter.dto.OpportunityDTO;
import com.furbo.config.HomeProperties;
import com.furbo.model.Order;
import com.furbo.repository.OrderRepository;
import com.furbo.repository.PlayerRepository;
import com.furbo.repository.TradeRepository;
import com.furbo.service.UserService;
import com.furbo.service.ranking.RankingService;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class MarketMoversService {

    private final OrderRepository orderRepository;
    private final TradeRepository tradeRepository;
    private final PlayerRepository playerRepository;
    private final RankingService rankingService;
    private final UserService userService;
    private final HomeProperties homeProperties;

    public MarketMoversService(OrderRepository orderRepository,
                               TradeRepository tradeRepository,
                               PlayerRepository playerRepository,
                               RankingService rankingService,
                               UserService userService,
                               HomeProperties homeProperties) {
        this.orderRepository = orderRepository;
        this.tradeRepository = tradeRepository;
        this.playerRepository = playerRepository;
        this.rankingService = rankingService;
        this.userService = userService;
        this.homeProperties = homeProperties;
    }

    public com.furbo.adapter.dto.MarketMoversDTO getMarket(String userEmail) {
        Long userId = userEmail != null ? userService.findUserIdByEmail(userEmail) : null;
        BigDecimal threshold = homeProperties.market().discountThresholdPercent();
        int periodDays = homeProperties.market().periodDays();

        List<CandidateOrder> candidateOrders = getCandidateOrders();
        List<MostTradedDTO> mostTraded = getMostTraded(periodDays);

        List<CandidateOrder> filteredOrders = candidateOrders.stream()
                .filter(o -> userId == null || !o.userId().equals(userId))
                .toList();

        Map<PlayerPriceKey, List<CandidateOrder>> groupedByPlayerAndPrice = filteredOrders.stream()
                .collect(Collectors.groupingBy(o -> new PlayerPriceKey(o.playerId(), o.price().stripTrailingZeros())));

        List<OpportunityDTO> opportunities = new ArrayList<>();
        for (Map.Entry<PlayerPriceKey, List<CandidateOrder>> entry : groupedByPlayerAndPrice.entrySet()) {
            PlayerPriceKey key = entry.getKey();
            Long playerId = key.playerId();
            List<CandidateOrder> orders = entry.getValue();

            Optional<BigDecimal> curPriceOpt = rankingService.getCurrentPrice(playerId);
            if (curPriceOpt.isEmpty()) continue;
            BigDecimal currentPrice = curPriceOpt.get();

            BigDecimal askPrice = orders.get(0).price();

            int availableQuantity = orders.stream()
                    .mapToInt(CandidateOrder::quantityRemaining)
                    .sum();

            BigDecimal discountPercent = currentPrice.subtract(askPrice)
                    .divide(currentPrice, 4, RoundingMode.HALF_UP)
                    .multiply(BigDecimal.valueOf(100))
                    .setScale(2, RoundingMode.HALF_UP);

            if (discountPercent.compareTo(threshold) < 0) {
                continue;
            }

            var player = playerRepository.findById(playerId).orElse(null);
            if (player == null) continue;

            opportunities.add(new OpportunityDTO(
                    playerId,
                    player.getName(),
                    player.getTeam(),
                    player.getLeague(),
                    currentPrice.setScale(2, RoundingMode.HALF_UP),
                    askPrice.setScale(2, RoundingMode.HALF_UP),
                    discountPercent,
                    availableQuantity
            ));
        }

        int topSize = homeProperties.topSize();
        List<OpportunityDTO> sortedOpportunities = opportunities.stream()
                .sorted(Comparator.comparing(OpportunityDTO::discountPercent, Comparator.reverseOrder())
                        .thenComparing(OpportunityDTO::availableQuantity, Comparator.reverseOrder())
                        .thenComparing(OpportunityDTO::playerId))
                .limit(topSize)
                .collect(Collectors.toList());

        List<MostTradedDTO> limitedMostTraded = mostTraded.stream()
                .sorted(Comparator.comparing(MostTradedDTO::tokensTraded, Comparator.reverseOrder())
                        .thenComparing(MostTradedDTO::trades, Comparator.reverseOrder())
                        .thenComparing(MostTradedDTO::currentPrice, Comparator.nullsLast(Comparator.reverseOrder()))
                        .thenComparing(MostTradedDTO::playerId))
                .limit(topSize)
                .collect(Collectors.toList());

        return new com.furbo.adapter.dto.MarketMoversDTO(
                LocalDateTime.now(),
                threshold,
                periodDays,
                sortedOpportunities,
                limitedMostTraded
        );
    }

    @Cacheable(cacheNames = "marketMovers", key = "'candidate_orders'")
    public List<CandidateOrder> getCandidateOrders() {
        List<Order> openSellOrders = orderRepository.findOpenSellOrdersForOpportunities();
        List<CandidateOrder> candidates = new ArrayList<>();
        BigDecimal threshold = homeProperties.market().discountThresholdPercent();

        for (Order o : openSellOrders) {
            Optional<BigDecimal> curPriceOpt = rankingService.getCurrentPrice(o.getPlayerId());
            if (curPriceOpt.isEmpty() || o.getPrice() == null) continue;
            BigDecimal currentPrice = curPriceOpt.get();

            BigDecimal discountPercent = currentPrice.subtract(o.getPrice())
                    .divide(currentPrice, 4, RoundingMode.HALF_UP)
                    .multiply(BigDecimal.valueOf(100))
                    .setScale(2, RoundingMode.HALF_UP);

            if (discountPercent.compareTo(BigDecimal.ZERO) > 0) {
                candidates.add(new CandidateOrder(o.getId(), o.getUserId(), o.getPlayerId(), o.getPrice(), o.getQuantityRemaining(), discountPercent));
            }
        }
        return candidates;
    }

    @Cacheable(cacheNames = "marketMovers", key = "'most_traded_' + #periodDays")
    public List<MostTradedDTO> getMostTraded(int periodDays) {
        LocalDateTime since = LocalDateTime.now().minusDays(periodDays);
        List<Object[]> rows = tradeRepository.findTopTradedPlayersSince(since, PageRequest.of(0, homeProperties.topSize() * 2));
        List<MostTradedDTO> result = new ArrayList<>();

        for (Object[] row : rows) {
            Long playerId = row[0] != null ? ((Number) row[0]).longValue() : null;
            if (playerId == null) continue;
            long trades = row[1] != null ? ((Number) row[1]).longValue() : 0L;
            long tokensTraded = row[2] != null ? ((Number) row[2]).longValue() : 0L;
            BigDecimal volume = row[3] != null ? (BigDecimal) row[3] : BigDecimal.ZERO;

            var player = playerRepository.findById(playerId).orElse(null);
            if (player == null) continue;

            BigDecimal currentPrice = rankingService.getCurrentPrice(playerId).orElse(BigDecimal.ZERO);

            result.add(new MostTradedDTO(
                    playerId,
                    player.getName(),
                    player.getTeam(),
                    player.getLeague(),
                    trades,
                    tokensTraded,
                    volume.setScale(2, RoundingMode.HALF_UP),
                    currentPrice.setScale(2, RoundingMode.HALF_UP)
            ));
        }
        return result;
    }

    public record CandidateOrder(
            Long orderId,
            Long userId,
            Long playerId,
            BigDecimal price,
            int quantityRemaining,
            BigDecimal discountPercent
    ) {}

    private record PlayerPriceKey(
            Long playerId,
            BigDecimal normalizedPrice
    ) {}
}
