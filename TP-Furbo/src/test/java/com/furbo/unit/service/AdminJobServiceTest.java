package com.furbo.unit.service;

import com.furbo.adapter.dto.AdminJobDTO;
import com.furbo.adapter.dto.AdminJobsStatusDTO;
import com.furbo.config.ScraperProperties;
import com.furbo.exceptions.ConflictException;
import com.furbo.model.enums.JobStatus;
import com.furbo.model.enums.JobType;
import com.furbo.service.PlayerService;
import com.furbo.service.QuotationService;
import com.furbo.service.WhoScoredImportService;
import com.furbo.service.admin.*;
import com.furbo.service.matching.PlayerLinkService;
import com.furbo.model.enums.QuoteTrigger;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.io.TempDir;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.core.task.SyncTaskExecutor;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class AdminJobServiceTest {

    @Mock private PlayerService playerService;
    @Mock private WhoScoredScraperService scraperService;
    @Mock private CacheReplaceService cacheReplaceService;
    @Mock private WhoScoredImportService importService;
    @Mock private QuotationService quotationService;
    @Mock private PlayerLinkService playerLinkService;
    @Mock private ScraperProperties scraperProperties;
    @Mock private org.springframework.context.ApplicationEventPublisher eventPublisher;

    @TempDir
    Path tempDir;

    private AdminJobService adminJobService;

    @BeforeEach
    void setUp() {
        SyncTaskExecutor syncExecutor = new SyncTaskExecutor();
        adminJobService = new AdminJobService(
            syncExecutor,
            playerService,
            scraperService,
            cacheReplaceService,
            importService,
            quotationService,
            playerLinkService,
            scraperProperties,
            eventPublisher
        );
    }

    @Test
    void shouldStartAndCompleteRecalculateJobSuccessfully() {
        when(quotationService.recalculateAll(QuoteTrigger.MANUAL))
            .thenReturn(new QuotationService.RecalculateResult(10, 2, 0));

        adminJobService.startJob(JobType.RECALCULATE);

        AdminJobsStatusDTO status = adminJobService.getStatus();
        assertNull(status.current());
        assertEquals(1, status.lastByType().size());
        assertEquals(JobType.RECALCULATE, status.lastByType().get(0).type());
        assertEquals(JobStatus.SUCCESS, status.lastByType().get(0).status());
        verify(eventPublisher).publishEvent(any(AdminJobFinishedEvent.class));
    }

    @Test
    void shouldThrowConflictWhenJobIsAlreadyRunning() {
        org.springframework.core.task.TaskExecutor blockingExecutor = command -> {
            // Do not run immediately to keep currentJob RUNNING
        };
        AdminJobService slowService = new AdminJobService(
            blockingExecutor, playerService, scraperService, cacheReplaceService, importService, quotationService, playerLinkService, scraperProperties, eventPublisher
        );

        slowService.startJob(JobType.RECALCULATE);

        assertThrows(ConflictException.class, () -> slowService.startJob(JobType.RELINK));
    }

    @Test
    void shouldStartAndCompleteFootballDataJobSuccessfully() {
        when(playerService.fetchAndSavePlayers(any()))
            .thenReturn(new PlayerService.PlayerFetchResult(5, 2, List.of()));

        adminJobService.startJob(JobType.FOOTBALL_DATA);

        AdminJobsStatusDTO status = adminJobService.getStatus();
        assertEquals(JobStatus.SUCCESS, status.lastByType().get(0).status());
    }

    @Test
    void shouldStartAndCompleteWhoscoredJobSuccessfully() throws Exception {
        Path scraperDir = tempDir.resolve("scraper");
        Files.createDirectories(scraperDir);
        Files.writeString(scraperDir.resolve("leagues.json"), "{\"Premier-League\": 1}");
        Path cacheDir = scraperDir.resolve("cache");
        Files.createDirectories(cacheDir);

        when(scraperService.scrapeLeagues(any()))
            .thenReturn(new WhoScoredScraperService.ScraperResult(1, 4));
        when(cacheReplaceService.replaceCache())
            .thenReturn(new CacheReplaceService.ReplaceResult(1, 4));
        when(scraperProperties.resolvedRootDir()).thenReturn(tempDir);
        when(importService.importLeague(anyString()))
            .thenReturn(new WhoScoredImportService.ImportResult(1, 1, 0, 1));
        when(quotationService.recalculateAll(any()))
            .thenReturn(new QuotationService.RecalculateResult(10, 2, 0));

        adminJobService.startJob(JobType.WHOSCORED);

        AdminJobsStatusDTO status = adminJobService.getStatus();
        AdminJobDTO jobDTO = status.lastByType().stream()
            .filter(j -> j.type() == JobType.WHOSCORED)
            .findFirst()
            .orElse(null);
        assertNotNull(jobDTO);
        if (jobDTO.status() != JobStatus.SUCCESS) {
            jobDTO.steps().forEach(s -> System.out.println(s.type() + " -> " + s.status() + ": " + s.detail()));
        }
        assertEquals(JobStatus.SUCCESS, jobDTO.status());
    }

    @Test
    void shouldStartAndCompleteRelinkJobSuccessfully() {
        when(playerLinkService.relinkAll())
            .thenReturn(new com.furbo.adapter.dto.RelinkSummaryDTO(1, 1, 1, 1, 1, 1, 1, 1, List.of(), List.of()));

        adminJobService.startJob(JobType.RELINK);

        AdminJobsStatusDTO status = adminJobService.getStatus();
        AdminJobDTO jobDTO = status.lastByType().stream()
            .filter(j -> j.type() == JobType.RELINK)
            .findFirst()
            .orElse(null);
        assertNotNull(jobDTO);
        assertEquals(JobStatus.SUCCESS, jobDTO.status());
    }
}
