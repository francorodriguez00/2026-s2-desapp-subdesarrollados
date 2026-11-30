package com.furbo.unit.service.valuation;

import com.furbo.model.quoteStrategy.ConsistencyDisciplineStrategy;
import com.furbo.service.valuation.PlayerStatsSnapshot;
import com.furbo.service.valuation.PositionGroup;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class ConsistencyDisciplineStrategyTest {

    private final ConsistencyDisciplineStrategy strategy = new ConsistencyDisciplineStrategy();

    @Test
    void evaluatesCorrectly() {
        PlayerStatsSnapshot snapshot = new PlayerStatsSnapshot(
                1L, "Forward", 10, 900,
                10, 5, 2, 1, 3,
                8.0, 85.0, 2.0, 1.5, 1.0, 0.5, 0.8,
                1.2, 0.9, 1.1, 3.0, 0.4, 0.2, 2.5,
                50.0, 1.0, 3.0, 0.5, null
        );

        var cfg = new com.furbo.model.StrategyConfigData();
        cfg.setWeights(Map.of("FW", Map.of("rating", 1.0)));
        cfg.setRanges(Map.of("rating", Map.of("min", 0.0, "max", 10.0)));
        cfg.setMinMinutes(900);
        cfg.setBaseValue(100.0);
        cfg.setScaleFactor(50.0);

        var result = strategy.evaluate(snapshot, cfg);

        assertNotNull(result);
        assertEquals("CONSISTENCY_DISCIPLINE", strategy.code());
        assertEquals(PositionGroup.FW, result.group());
        assertEquals(new BigDecimal("0.8000"), result.score());
    }
}
