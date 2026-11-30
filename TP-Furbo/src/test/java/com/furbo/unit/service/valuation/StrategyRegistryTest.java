package com.furbo.unit.service.valuation;

import com.furbo.model.quoteStrategy.ConsistencyDisciplineStrategy;
import com.furbo.model.quoteStrategy.StrategyRegistry;
import com.furbo.model.quoteStrategy.TeamContributionStrategy;
import com.furbo.model.quoteStrategy.ValuationStrategy;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class StrategyRegistryTest {

    @Test
    void get_returnsCorrectStrategyByCode() {
        TeamContributionStrategy s1 = new TeamContributionStrategy();
        ConsistencyDisciplineStrategy s2 = new ConsistencyDisciplineStrategy();
        StrategyRegistry registry = new StrategyRegistry(List.of(s1, s2));

        ValuationStrategy retrieved1 = registry.get("TEAM_CONTRIBUTION");
        ValuationStrategy retrieved2 = registry.get("CONSISTENCY_DISCIPLINE");
        ValuationStrategy nonExistent = registry.get("UNKNOWN");

        assertNotNull(retrieved1);
        assertEquals("TEAM_CONTRIBUTION", retrieved1.code());

        assertNotNull(retrieved2);
        assertEquals("CONSISTENCY_DISCIPLINE", retrieved2.code());

        assertNull(nonExistent);
    }
}
