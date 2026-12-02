package com.furbo.service;

import com.furbo.model.PlayerQuote;
import com.furbo.repository.PlayerQuoteRepository;
import com.furbo.service.ranking.RankingService;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;

@Service
@Primary
public class QuotedPriceProvider implements PriceProvider {
    private final PlayerQuoteRepository quoteRepository;
    private final SimplePriceProvider fallback;
    private final RankingService rankingService;

    public QuotedPriceProvider(PlayerQuoteRepository quoteRepository, SimplePriceProvider fallback, RankingService rankingService) {
        this.quoteRepository = quoteRepository;
        this.fallback = fallback;
        this.rankingService = rankingService;
    }

    @Override
    @Transactional(readOnly = true)
    public BigDecimal getCurrentPrice(Long playerId) {
        return rankingService.getCurrentPrice(playerId)
                .orElseGet(() -> quoteRepository.findFirstByPlayerIdOrderByCalculatedAtDescIdDesc(playerId)
                        .map(PlayerQuote::getPrice)
                        .orElseGet(() -> fallback.getCurrentPrice(playerId)));
    }
}
