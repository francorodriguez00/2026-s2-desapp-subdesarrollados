package com.furbo.unit.service.admin;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.furbo.config.ScraperProperties;
import com.furbo.service.admin.ProcessRunner;
import com.furbo.service.admin.WhoScoredScraperService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.client.RestTemplate;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class WhoScoredScraperServiceTest {

    @Mock private ProcessRunner processRunner;
    @Mock private RestTemplate restTemplate;

    private ScraperProperties properties;
    private WhoScoredScraperService scraperService;

    @TempDir
    Path tempDir;

    @BeforeEach
    void setUp() throws IOException {
        Path scraperDir = tempDir.resolve("scraper");
        Files.createDirectories(scraperDir);
        Path leaguesJson = scraperDir.resolve("leagues.json");
        ObjectMapper mapper = new ObjectMapper();
        mapper.writeValue(leaguesJson.toFile(), Map.of("Premier-League", 1));

        properties = new ScraperProperties(
                tempDir.toString(),
                "python",
                "chrome",
                9222,
                true,
                30L,
                5L,
                2L
        );

        scraperService = new WhoScoredScraperService(properties, processRunner, restTemplate);
    }

    @Test
    void scrapeLeagues_successReusingChrome() throws Exception {
        when(restTemplate.getForObject(anyString(), eq(String.class))).thenReturn("{\"Browser\": \"Chrome\"}");
        Process pyProcess = mock(Process.class);
        when(pyProcess.getInputStream()).thenReturn(new ByteArrayInputStream("scraping done".getBytes()));
        when(pyProcess.waitFor(anyLong(), any())).thenReturn(true);
        when(pyProcess.exitValue()).thenReturn(0);
        when(processRunner.start(any(), any())).thenReturn(pyProcess);

        Path leagueTmp = tempDir.resolve("scraper").resolve("cache_tmp").resolve("Premier-League");
        Files.createDirectories(leagueTmp);
        Files.writeString(leagueTmp.resolve("test.json"), "{}");

        WhoScoredScraperService.ScraperResult result = scraperService.scrapeLeagues(msg -> {});
        assertNotNull(result);
        assertEquals(1, result.leaguesCount());
    }

    @Test
    void scrapeLeagues_throwsWhenLeaguesJsonNotFound() {
        try {
            Files.delete(tempDir.resolve("scraper").resolve("leagues.json"));
        } catch (IOException ignored) {}

        assertThrows(RuntimeException.class, () -> scraperService.scrapeLeagues(null));
    }
}
