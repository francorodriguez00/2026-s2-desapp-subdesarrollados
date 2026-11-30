package com.furbo.unit.service.ranking;

import com.furbo.adapter.dto.PlayerCatalogDTO;
import com.furbo.adapter.dto.RankingItemDTO;
import com.furbo.service.ranking.RankingEntry;
import com.furbo.service.ranking.RankingService;
import com.furbo.service.ranking.RankingSnapshot;
import com.furbo.service.ranking.RankingSnapshotProvider;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;

class RankingServiceTest {

    @Mock
    private RankingSnapshotProvider snapshotProvider;

    private RankingService rankingService;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
        rankingService = new RankingService(snapshotProvider);
    }

    @Test
    void calculateVariation_conValoresValidos_devuelvePorcentajeCorrecto() {
        BigDecimal var = RankingService.calculateVariation(BigDecimal.valueOf(150), BigDecimal.valueOf(100));
        assertEquals(0, new BigDecimal("50.00").compareTo(var));
    }

    @Test
    void calculateVariation_conPreviousZeroOrNull_devuelveNull() {
        assertNull(RankingService.calculateVariation(BigDecimal.valueOf(150), BigDecimal.ZERO));
        assertNull(RankingService.calculateVariation(BigDecimal.valueOf(150), null));
        assertNull(RankingService.calculateVariation(null, BigDecimal.valueOf(100)));
    }

    @Test
    void getCatalogPage_filtraYRespetaOrdenYJugadoresSinPrecio() {
        RankingEntry e1 = new RankingEntry(1L, "Messi", "FW", "Inter Miami", "MLS", BigDecimal.valueOf(100), BigDecimal.valueOf(80));
        RankingEntry e2 = new RankingEntry(2L, "Ronaldo", "FW", "Al Nassr", "SAUDI", BigDecimal.valueOf(90), BigDecimal.valueOf(100));
        RankingEntry e3 = new RankingEntry(3L, "Sin Precio", "MF", "Team X", "MLS", null, null);

        RankingSnapshot snapshot = new RankingSnapshot(List.of(e1, e2, e3), Map.of(1L, e1, 2L, e2, 3L, e3), LocalDateTime.now(), "123");
        when(snapshotProvider.getSnapshot()).thenReturn(snapshot);

        Page<PlayerCatalogDTO> page = rankingService.getCatalogPage("MLS", "", "", PageRequest.of(0, 10));
        assertEquals(2, page.getTotalElements());
        assertEquals("Messi", page.getContent().get(0).getName());
        assertEquals("Sin Precio", page.getContent().get(1).getName());
        assertNull(page.getContent().get(1).getPrice());
    }

    @Test
    void getRanking_calculaRankGlobalAntesDeFiltrarYExcluyeSinPrecio() {
        RankingEntry e1 = new RankingEntry(1L, "Messi", "FW", "Inter Miami", "MLS", BigDecimal.valueOf(100), BigDecimal.valueOf(80));
        RankingEntry e2 = new RankingEntry(2L, "Ronaldo", "FW", "Al Nassr", "SAUDI", BigDecimal.valueOf(90), BigDecimal.valueOf(100));
        RankingEntry e3 = new RankingEntry(3L, "Sin Precio", "MF", "Team X", "MLS", null, null);
        RankingEntry e4 = new RankingEntry(4L, "Pelele", "FW", "Team Y", "MLS", BigDecimal.valueOf(50), BigDecimal.valueOf(40));

        RankingSnapshot snapshot = new RankingSnapshot(List.of(e1, e2, e3, e4), Map.of(1L, e1, 2L, e2, 3L, e3, 4L, e4), LocalDateTime.now(), "123");
        when(snapshotProvider.getSnapshot()).thenReturn(snapshot);

        Page<RankingItemDTO> rankingMLS = rankingService.getRanking("MLS", "", PageRequest.of(0, 10));
        assertEquals(2, rankingMLS.getTotalElements());
        // Messi is global rank 1, Pelele is global rank 3
        assertEquals(1, rankingMLS.getContent().get(0).rank());
        assertEquals(3, rankingMLS.getContent().get(1).rank());
    }
}
