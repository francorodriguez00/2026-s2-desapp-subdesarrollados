package com.furbo.service;

import com.furbo.exceptions.BusinessRuleException;
import com.furbo.model.*;
import com.furbo.model.enums.QuoteTrigger;
import com.furbo.repository.*;
import com.furbo.service.valuation.*;
import com.furbo.model.quoteStrategy.StrategyRegistry;
import com.furbo.model.quoteStrategy.ValuationStrategy;
import com.furbo.service.metrics.FurboMetrics;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDateTime;
import java.util.*;

@Service
public class QuotationService {
    private static final Logger log = LoggerFactory.getLogger(QuotationService.class);
    private final StrategyConfigRepository configRepository;
    private final PlayerQuoteRepository quoteRepository;
    private final PlayerStatsSource statsSource;
    private final StrategyRegistry registry;
    private final FurboMetrics furboMetrics;
    private final org.springframework.context.ApplicationEventPublisher eventPublisher;

    public QuotationService(StrategyConfigRepository cr, PlayerQuoteRepository qr, PlayerStatsSource ss, StrategyRegistry sr, FurboMetrics fm, org.springframework.context.ApplicationEventPublisher ep) {
        this.configRepository = cr;
        this.quoteRepository = qr;
        this.statsSource = ss;
        this.registry = sr;
        this.furboMetrics = fm;
        this.eventPublisher = ep;
    }

    public record RecalculateResult(int quotedCount, int skippedCount, int discardedNullIdCount) {}

    @Transactional
    public RecalculateResult recalculateAll(QuoteTrigger trigger) {
        String triggerName = trigger != null ? trigger.name() : "MANUAL";
        return furboMetrics.recordRecalculation(triggerName, () -> {
            StrategyConfig activeCfg = configRepository.findByActiveTrue()
                    .orElseThrow(() -> new BusinessRuleException("No hay una estrategia activa"));
            ValuationStrategy strategy = registry.get(activeCfg.getStrategyCode());

            int quotedCount = 0;
            int skippedCount = 0;
            int discardedNullIdCount = 0;

            for (PlayerStatsSnapshot s : statsSource.findAll()) {
                if (s.playerId() == null) {
                    discardedNullIdCount++;
                    continue;
                }

                QuoteResult res = strategy.evaluate(s, activeCfg.getConfigJson());
                if (res != null) {
                    PlayerQuote q = PlayerQuote.builder()
                            .playerId(s.playerId())
                            .strategyCode(activeCfg.getStrategyCode())
                            .strategyVersion(activeCfg.getVersion())
                            .strategyConfigId(activeCfg.getId())
                            .score(res.score())
                            .price(res.price())
                            .calculatedAt(LocalDateTime.now())
                            .trigger(trigger)
                            .build();
                    quoteRepository.save(q);
                    furboMetrics.recordQuoteCreated(activeCfg.getStrategyCode());
                    quotedCount++;
                }
            }
            log.info("Recálculo finalizado. Cotizados: {}, Sin cambios: {}, Descartados por playerId null: {}", 
                quotedCount, skippedCount, discardedNullIdCount);

            if (quotedCount > 0) {
                eventPublisher.publishEvent(new com.furbo.service.ranking.RankingDesactualizadoEvent());
            }

            return new RecalculateResult(quotedCount, skippedCount, discardedNullIdCount);
        });
    }

    @Transactional
    public void activate(String code, Integer version) {
        configRepository.findByActiveTrue().ifPresent(c -> {
            c.setActive(false);
            configRepository.save(c);
        });
        configRepository.findByStrategyCodeAndVersion(code, version)
                .ifPresentOrElse(c -> {
                    c.setActive(true);
                    configRepository.save(c);
                }, () -> { throw new IllegalArgumentException("Version not found"); });
    }

    @Transactional
    public void createNewVersion(String code, StrategyConfigData data) {
        StrategyConfig last = configRepository.findTopByStrategyCodeOrderByVersionDesc(code)
                .orElseThrow(() -> new IllegalArgumentException("Strategy code not found"));
        StrategyConfig next = StrategyConfig.builder()
                .strategyCode(code)
                .version(last.getVersion() + 1)
                .configJson(data)
                .active(true)
                .createdAt(LocalDateTime.now())
                .build();
        
        configRepository.findByActiveTrue().ifPresent(c -> {
            c.setActive(false);
            configRepository.save(c);
        });
        
        configRepository.save(next);
    }

    @Transactional
    public void activateLatest(String code) {
        StrategyConfig latest = configRepository.findTopByStrategyCodeOrderByVersionDesc(code)
                .orElseThrow(() -> new IllegalArgumentException("Strategy code not found: " + code));
        activate(code, latest.getVersion());
    }

    @Transactional(readOnly = true)
    public List<StrategyConfig> listAllConfigs() {
        return configRepository.findAll();
    }
}
