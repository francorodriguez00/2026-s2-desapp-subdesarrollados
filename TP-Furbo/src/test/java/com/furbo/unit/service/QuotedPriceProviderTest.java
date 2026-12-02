package com.furbo.unit.service;

import com.furbo.model.PlayerQuote;
import com.furbo.repository.PlayerQuoteRepository;
import com.furbo.service.QuotedPriceProvider;
import com.furbo.service.SimplePriceProvider;
import com.furbo.service.ranking.RankingService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class QuotedPriceProviderTest {

    @Mock
    private PlayerQuoteRepository quoteRepository;

    @Mock
    private SimplePriceProvider fallback;

    @Mock
    private RankingService rankingService;

    private QuotedPriceProvider priceProvider;

    @BeforeEach
    void setUp() {
        priceProvider = new QuotedPriceProvider(quoteRepository, fallback, rankingService);
    }

    @Test
    void getCurrentPrice_fromRankingService_whenPresent() {
        when(rankingService.getCurrentPrice(1L)).thenReturn(Optional.of(BigDecimal.valueOf(150)));

        BigDecimal price = priceProvider.getCurrentPrice(1L);

        assertEquals(0, BigDecimal.valueOf(150).compareTo(price));
    }

    @Test
    void getCurrentPrice_fromQuoteRepository_whenRankingAbsent() {
        when(rankingService.getCurrentPrice(1L)).thenReturn(Optional.empty());
        PlayerQuote quote = new PlayerQuote();
        quote.setPrice(BigDecimal.valueOf(120));
        when(quoteRepository.findFirstByPlayerIdOrderByCalculatedAtDescIdDesc(1L)).thenReturn(Optional.of(quote));

        BigDecimal price = priceProvider.getCurrentPrice(1L);

        assertEquals(0, BigDecimal.valueOf(120).compareTo(price));
    }

    @Test
    void getCurrentPrice_fromFallback_whenBothAbsent() {
        when(rankingService.getCurrentPrice(1L)).thenReturn(Optional.empty());
        when(quoteRepository.findFirstByPlayerIdOrderByCalculatedAtDescIdDesc(1L)).thenReturn(Optional.empty());
        when(fallback.getCurrentPrice(1L)).thenReturn(BigDecimal.ONE);

        BigDecimal price = priceProvider.getCurrentPrice(1L);

        assertEquals(0, BigDecimal.ONE.compareTo(price));
    }
}
