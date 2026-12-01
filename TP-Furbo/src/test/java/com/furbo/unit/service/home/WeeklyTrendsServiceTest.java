package com.furbo.unit.service.home;

import com.furbo.adapter.dto.WeeklyTrendsDTO;
import com.furbo.config.HomeProperties;
import com.furbo.repository.PlayerQuoteRepository;
import com.furbo.repository.StrategyConfigRepository;
import com.furbo.service.home.WeeklyTrendsService;
import com.furbo.service.valuation.PlayerStatsSnapshot;
import com.furbo.service.valuation.PlayerStatsSource;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class WeeklyTrendsServiceTest {

    @Mock
    private PlayerQuoteRepository playerQuoteRepository;

    @Mock
    private StrategyConfigRepository strategyConfigRepository;

    @Mock
    private PlayerStatsSource playerStatsSource;

    private HomeProperties homeProperties;
    private WeeklyTrendsService weeklyTrendsService;

    @BeforeEach
    void setUp() {
        homeProperties = new HomeProperties(5, new HomeProperties.Trends(7), new HomeProperties.Market(BigDecimal.valueOf(5), 7));
        weeklyTrendsService = new WeeklyTrendsService(playerQuoteRepository, strategyConfigRepository, playerStatsSource, homeProperties);
    }

    @Test
    void getTrends_returnsEmptyListsWhenNoData() {
        when(playerQuoteRepository.findTrendsDataNative(any())).thenReturn(Collections.emptyList());
        when(playerStatsSource.findAll()).thenReturn(Collections.emptyList());
        when(strategyConfigRepository.findAll()).thenReturn(Collections.emptyList());

        WeeklyTrendsDTO dto = weeklyTrendsService.getTrends();

        assertNotNull(dto);
        assertNotNull(dto.risers());
        assertNotNull(dto.fallers());
        assertTrue(dto.risers().isEmpty());
        assertTrue(dto.fallers().isEmpty());
    }

    @Test
    void getTrends_returnsRisersAndFallersCorrectly() {
        LocalDateTime now = LocalDateTime.now();
        // Row format: p.id, p.name, p.team, p.league, p.position, c.price, c.score, c.calc_at, r.price, r.score, r.calc_at, code, version, configId
        Object[] riserRow = new Object[]{
                1L, "Haaland", "City", "PL", "Offence",
                BigDecimal.valueOf(110), BigDecimal.valueOf(0.5), java.sql.Timestamp.valueOf(now),
                BigDecimal.valueOf(100), BigDecimal.valueOf(0.4), java.sql.Timestamp.valueOf(now.minusDays(7)),
                "CONSISTENCY_DISCIPLINE", 1, 1L
        };
        Object[] fallerRow = new Object[]{
                2L, "De Bruyne", "City", "PL", "Midfield",
                BigDecimal.valueOf(90), BigDecimal.valueOf(0.4), java.sql.Timestamp.valueOf(now),
                BigDecimal.valueOf(100), BigDecimal.valueOf(0.5), java.sql.Timestamp.valueOf(now.minusDays(7)),
                "CONSISTENCY_DISCIPLINE", 1, 1L
        };

        when(playerQuoteRepository.findTrendsDataNative(any())).thenReturn(List.of(riserRow, fallerRow));
        when(playerStatsSource.findAll()).thenReturn(List.of(
                new PlayerStatsSnapshot(1L, "FW", 10, 900, 5, 2, 0, 0, 1, 7.5, 80.0, 1.0, 1.0, 1.0, 1.0, 1.0, 1.0, 1.0, 1.0, 1.0, 1.0, 1.0, 1.0, 1.0, 1.0, 1.0, 1.0, now),
                new PlayerStatsSnapshot(2L, "MF", 10, 900, 1, 5, 0, 0, 1, 7.5, 80.0, 1.0, 1.0, 1.0, 1.0, 1.0, 1.0, 1.0, 1.0, 1.0, 1.0, 1.0, 1.0, 1.0, 1.0, 1.0, 1.0, now)
        ));
        when(strategyConfigRepository.findAll()).thenReturn(Collections.emptyList());

        WeeklyTrendsDTO dto = weeklyTrendsService.getTrends();

        assertNotNull(dto);
        assertEquals(1, dto.risers().size());
        assertEquals(1, dto.fallers().size());
        assertEquals("Haaland", dto.risers().get(0).name());
        assertEquals(BigDecimal.valueOf(10.00).setScale(2), dto.risers().get(0).variationPercent());
        assertEquals("De Bruyne", dto.fallers().get(0).name());
        assertEquals(BigDecimal.valueOf(-10.00).setScale(2), dto.fallers().get(0).variationPercent());
    }
}
