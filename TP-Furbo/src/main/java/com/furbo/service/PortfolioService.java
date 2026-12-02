package com.furbo.service;

import com.furbo.adapter.dto.PortfolioResponseDTO;
import com.furbo.model.Player;
import com.furbo.model.Portfolio;
import com.furbo.model.PosicionPorJugador;
import com.furbo.model.User;
import com.furbo.repository.PlayerRepository;
import com.furbo.repository.PortfolioRepository;
import com.furbo.repository.TransactionRepository;
import com.furbo.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class PortfolioService {

    private final PortfolioRepository portfolioRepository;
    private final TransactionRepository transactionRepository;
    private final UserRepository userRepository;
    private final PlayerRepository playerRepository;
    private final PriceProvider priceProvider;

    public PortfolioResponseDTO getPortfolioForUserEmail(String email) {
        User user = userRepository.findByEmail(email).orElseThrow();
        Portfolio portfolio = portfolioRepository.findByUser(user).orElseGet(() -> {
            Portfolio p = new Portfolio();
            p.setUser(user);
            return portfolioRepository.save(p);
        });

        List<PosicionPorJugador> activePositions = portfolio.getPosiciones().stream()
                .filter(p -> p.getCantidad() > 0)
                .collect(Collectors.toList());

        List<Long> playerIds = activePositions.stream()
                .map(PosicionPorJugador::getPlayerId)
                .distinct()
                .collect(Collectors.toList());

        Map<Long, Player> playerMap = playerRepository.findAllById(playerIds).stream()
                .collect(Collectors.toMap(Player::getId, java.util.function.Function.identity(), (p1, p2) -> p1));

        List<Object[]> summaries = transactionRepository.getPurchaseSummariesByBuyerId(user.getId());
        Map<Long, PurchaseSummary> purchaseMap = new HashMap<>();
        for (Object[] row : summaries) {
            Long playerId = row[0] != null ? ((Number) row[0]).longValue() : null;
            int totalQty = row[1] != null ? ((Number) row[1]).intValue() : 0;
            BigDecimal totalAmt = row[2] != null ? (BigDecimal) row[2] : BigDecimal.ZERO;
            if (playerId != null) {
                purchaseMap.put(playerId, new PurchaseSummary(totalQty, totalAmt));
            }
        }

        BigDecimal totalInvertido = BigDecimal.ZERO;
        List<PortfolioResponseDTO.PositionDTO> posDTOs = activePositions.stream()
                .map(p -> {
                    Player player = playerMap.getOrDefault(p.getPlayerId(), new Player());
                    BigDecimal price = priceProvider.getCurrentPrice(p.getPlayerId());

                    PurchaseSummary summary = purchaseMap.get(p.getPlayerId());
                    BigDecimal totalInvertidoJugador = summary != null ? summary.totalAmount() : BigDecimal.ZERO;
                    int cantidadComprada = summary != null ? summary.totalQuantity() : 0;
                    BigDecimal precioPromedio = cantidadComprada > 0 ? totalInvertidoJugador.divide(BigDecimal.valueOf(cantidadComprada), 2, RoundingMode.HALF_UP) : BigDecimal.ZERO;

                    BigDecimal valorTotal = price.multiply(BigDecimal.valueOf(p.getCantidad()));
                    BigDecimal porcentajeGanancia = BigDecimal.ZERO;
                    if (precioPromedio.compareTo(BigDecimal.ZERO) > 0) {
                        porcentajeGanancia = price.subtract(precioPromedio).divide(precioPromedio, 4, RoundingMode.HALF_UP).multiply(BigDecimal.valueOf(100));
                    }

                    return new PortfolioResponseDTO.PositionDTO(p.getPlayerId(), player.getName(), p.getCantidad(), price, valorTotal, precioPromedio, porcentajeGanancia);
                })
                .collect(Collectors.toList());

        for (PortfolioResponseDTO.PositionDTO pos : posDTOs) {
            totalInvertido = totalInvertido.add(pos.getValorTotal());
        }

        return new PortfolioResponseDTO(posDTOs, user.getBalance(), totalInvertido, user.getName());
    }

    public record PurchaseSummary(int totalQuantity, BigDecimal totalAmount) {}
}
