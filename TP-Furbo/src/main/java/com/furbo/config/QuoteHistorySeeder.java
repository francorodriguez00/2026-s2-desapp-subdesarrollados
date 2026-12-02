package com.furbo.config;

import com.furbo.model.PlayerQuote;
import com.furbo.model.enums.QuoteTrigger;
import com.furbo.repository.PlayerQuoteRepository;
import com.furbo.service.ranking.RankingSnapshotProvider;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Random;

@Component
@Profile("seed-quotes")
@Order(10)
public class QuoteHistorySeeder implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(QuoteHistorySeeder.class);

    private final PlayerQuoteRepository quoteRepository;
    private final RankingSnapshotProvider snapshotProvider;
    private final int weeks;
    private final long randomSeed;

    public QuoteHistorySeeder(
            PlayerQuoteRepository quoteRepository,
            RankingSnapshotProvider snapshotProvider,
            @Value("${furbo.seed.quotes.weeks:5}") int weeks,
            @Value("${furbo.seed.quotes.random-seed:42}") long randomSeed) {
        this.quoteRepository = quoteRepository;
        this.snapshotProvider = snapshotProvider;
        this.weeks = weeks;
        this.randomSeed = randomSeed;
    }

    @Override
    @Transactional
    public void run(String... args) {
        log.info("Iniciando seeder de historial de cotizaciones (semanas: {}, semilla: {})", weeks, randomSeed);

        List<Long> playerIds = quoteRepository.findAll().stream()
                .map(PlayerQuote::getPlayerId)
                .distinct()
                .toList();

        if (playerIds.isEmpty()) {
            log.warn("No se encontraron jugadores con cotizaciones para generar historial.");
            return;
        }

        List<PlayerQuote> newQuotes = new ArrayList<>();
        LocalDateTime now = LocalDateTime.now();

        for (Long playerId : playerIds) {
            Optional<PlayerQuote> latestOpt = quoteRepository.findFirstByPlayerIdOrderByCalculatedAtDescIdDesc(playerId);
            if (latestOpt.isEmpty()) {
                continue;
            }
            PlayerQuote latest = latestOpt.get();
            BigDecimal currentPrice = latest.getPrice();
            if (currentPrice == null || currentPrice.compareTo(BigDecimal.ZERO) <= 0) {
                continue;
            }

            Random random = new Random(randomSeed + playerId);
            int trendType = (int) (Math.abs(playerId) % 3);

            BigDecimal runningPrice = currentPrice;

            for (int i = 1; i <= weeks; i++) {
                LocalDateTime calcAt = now.minusDays(7 * i);

                List<PlayerQuote> existing = quoteRepository.findByPlayerIdAndCalculatedAtBetweenOrderByCalculatedAtAscIdAsc(
                        playerId, calcAt.minusHours(12), calcAt.plusHours(12));
                if (!existing.isEmpty()) {
                    continue;
                }

                double baseVar = (random.nextDouble() * 0.24) - 0.12;
                if (trendType == 0) {
                    baseVar += 0.03;
                } else if (trendType == 1) {
                    baseVar -= 0.03;
                }

                BigDecimal multiplier = BigDecimal.valueOf(1.0 + baseVar);
                runningPrice = runningPrice.divide(multiplier, 4, RoundingMode.HALF_UP);
                if (runningPrice.compareTo(BigDecimal.ZERO) <= 0) {
                    runningPrice = BigDecimal.valueOf(0.50);
                }
                BigDecimal historicalPrice = runningPrice.setScale(2, RoundingMode.HALF_UP);

                BigDecimal historicalScore = latest.getScore() != null 
                        ? latest.getScore().multiply(historicalPrice.divide(currentPrice, 4, RoundingMode.HALF_UP))
                          .setScale(4, RoundingMode.HALF_UP)
                        : BigDecimal.valueOf(5.0000);

                PlayerQuote historicalQuote = PlayerQuote.builder()
                        .playerId(playerId)
                        .strategyCode(latest.getStrategyCode())
                        .strategyVersion(latest.getStrategyVersion())
                        .strategyConfigId(latest.getStrategyConfigId())
                        .score(historicalScore)
                        .price(historicalPrice)
                        .calculatedAt(calcAt)
                        .trigger(QuoteTrigger.SCHEDULED)
                        .build();

                newQuotes.add(historicalQuote);
            }
        }

        if (!newQuotes.isEmpty()) {
            quoteRepository.saveAll(newQuotes);
            snapshotProvider.evict();
            log.info("Se generaron e insertaron {} cotizaciones históricas en lote exitosamente.", newQuotes.size());
        } else {
            log.info("No se requirió insertar nuevas cotizaciones históricas (idempotencia o sin datos).");
        }
    }
}
