package com.furbo.unit.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.furbo.repository.PlayerSeasonStatsRepository;
import com.furbo.service.WhoScoredImportService;
import com.furbo.service.matching.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class WhoScoredImportServiceTest {

    @Mock
    private PlayerSeasonStatsRepository repository;
    @Mock
    private PlayerMatcherService matcherService;
    @Mock
    private PlayerLinkResolver linkResolver;

    @InjectMocks
    private WhoScoredImportService importService;

    @Test
    void importLeague_emptyOrNonexistentDirectory_returnsZero(@TempDir Path tempDir) {
        WhoScoredImportService.ImportResult result = importService.importLeague(tempDir.resolve("nonexistent").toString());
        assertEquals(0, result.filesRead());
        assertEquals(0, result.newFiles());
    }

    @Test
    void importLeague_validPageJson_importsSuccessfully(@TempDir Path tempDir) throws Exception {
        Path pageFile = tempDir.resolve("page_1.json");
        Map<String, Object> playerMap = new HashMap<>();
        playerMap.put("playerId", 101L);
        playerMap.put("teamId", 1);
        playerMap.put("tournamentId", 10);
        playerMap.put("seasonId", 2026);
        playerMap.put("name", "Player One");
        playerMap.put("firstName", "Player");
        playerMap.put("lastName", "One");
        playerMap.put("teamName", "Team A");
        playerMap.put("tournamentName", "League A");
        playerMap.put("seasonName", "2026");
        playerMap.put("minsPlayed", 90);
        playerMap.put("rating", 7.5);

        Map<String, Object> data = Map.of(
            "playerTableStats", List.of(playerMap)
        );
        new ObjectMapper().writeValue(pageFile.toFile(), data);

        when(repository.findAll()).thenReturn(List.of());
        when(matcherService.buildContext()).thenReturn(new MatchContext(Map.of(), Map.of(), Map.of(), Map.of(), Map.of(), Set.of()));
        
        when(linkResolver.resolve(anyString(), any(), any(), any(), anyBoolean()))
            .thenReturn(LinkOutcome.builder().outcome(LinkOutcome.Type.UNMATCHED).build());

        WhoScoredImportService.ImportResult result = importService.importLeague(tempDir.toString());

        assertEquals(1, result.filesRead());
        assertEquals(1, result.newFiles());
        verify(repository).saveAll(anyList());
    }
}
