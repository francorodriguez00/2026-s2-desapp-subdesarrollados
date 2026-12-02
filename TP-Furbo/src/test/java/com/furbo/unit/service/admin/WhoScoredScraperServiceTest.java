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
    void scrapeLeagues_launchesChromeAndSuccess() throws Exception {
        int port = properties.cdpPort();
        // version check fails -> launches Chrome
        when(restTemplate.getForObject(eq("http://localhost:" + port + "/json/version"), eq(String.class))).thenThrow(new RuntimeException("Not running"));
        // tab check succeeds
        when(restTemplate.getForObject(eq("http://localhost:" + port + "/json"), eq(String.class))).thenReturn("[{\"url\": \"https://www.whoscored.com\"}]");

        Process chromeProcess = mock(Process.class);
        Process pyProcess = mock(Process.class);
        when(pyProcess.getInputStream()).thenReturn(new ByteArrayInputStream("done".getBytes()));
        when(pyProcess.waitFor(anyLong(), any())).thenReturn(true);
        when(pyProcess.exitValue()).thenReturn(0);

        doReturn(chromeProcess).when(processRunner).start(argThat(cmd -> cmd.contains("chrome")), any());
        doReturn(pyProcess).when(processRunner).start(argThat(cmd -> cmd.contains("python")), any());

        WhoScoredScraperService.ScraperResult result = scraperService.scrapeLeagues(null);
        assertNotNull(result);
        assertEquals(1, result.leaguesCount());
        verify(processRunner).destroy(chromeProcess);
    }

    @Test
    void scrapeLeagues_chromeTabNotReady_throwsException() throws Exception {
        int port = properties.cdpPort();
        when(restTemplate.getForObject(eq("http://localhost:" + port + "/json/version"), eq(String.class))).thenThrow(new RuntimeException("Not running"));
        when(restTemplate.getForObject(eq("http://localhost:" + port + "/json"), eq(String.class))).thenReturn("[]");

        Process chromeProcess = mock(Process.class);
        doReturn(chromeProcess).when(processRunner).start(argThat(cmd -> cmd.contains("chrome")), any());

        // use small timeout properties if possible or test timeout
        assertThrows(RuntimeException.class, () -> scraperService.scrapeLeagues(msg -> {}));
        verify(processRunner).destroy(chromeProcess);
    }

    @Test
    void scrapeLeagues_pythonTimeout_throwsException() throws Exception {
        when(restTemplate.getForObject(anyString(), eq(String.class))).thenReturn("{\"Browser\": \"Chrome\"}");
        Process pyProcess = mock(Process.class);
        when(pyProcess.getInputStream()).thenReturn(new ByteArrayInputStream("".getBytes()));
        when(pyProcess.waitFor(anyLong(), any())).thenReturn(false);
        doReturn(pyProcess).when(processRunner).start(any(), any());

        assertThrows(RuntimeException.class, () -> scraperService.scrapeLeagues(msg -> {}));
        verify(processRunner).destroy(pyProcess);
    }

    @Test
    void scrapeLeagues_pythonNonZeroExitCode_throwsException() throws Exception {
        when(restTemplate.getForObject(anyString(), eq(String.class))).thenReturn("{\"Browser\": \"Chrome\"}");
        Process pyProcess = mock(Process.class);
        when(pyProcess.getInputStream()).thenReturn(new ByteArrayInputStream("".getBytes()));
        when(pyProcess.waitFor(anyLong(), any())).thenReturn(true);
        when(pyProcess.exitValue()).thenReturn(1);
        doReturn(pyProcess).when(processRunner).start(any(), any());

        assertThrows(RuntimeException.class, () -> scraperService.scrapeLeagues(msg -> {}));
    }

    @Test
    void cleanup_destroysLaunchedProcess() throws Exception {
        int port = properties.cdpPort();
        when(restTemplate.getForObject(eq("http://localhost:" + port + "/json/version"), eq(String.class))).thenThrow(new RuntimeException("Not running"));
        when(restTemplate.getForObject(eq("http://localhost:" + port + "/json"), eq(String.class))).thenReturn("[{\"url\": \"https://www.whoscored.com\"}]");

        Process chromeProcess = mock(Process.class);
        Process pyProcess = mock(Process.class);
        when(pyProcess.getInputStream()).thenReturn(new ByteArrayInputStream("done".getBytes()));
        when(pyProcess.waitFor(anyLong(), any())).thenReturn(true);
        when(pyProcess.exitValue()).thenReturn(0);

        doReturn(chromeProcess).when(processRunner).start(argThat(cmd -> cmd.contains("chrome")), any());
        doReturn(pyProcess).when(processRunner).start(argThat(cmd -> cmd.contains("python")), any());

        // Run scrapeLeagues where chrome is launched and NOT reused (so reusedChrome = false, launchedChromeProcess is set)
        scraperService.scrapeLeagues(null);

        // Call cleanup
        scraperService.cleanup();
        verify(processRunner, atLeastOnce()).destroy(chromeProcess);
    }

    @Test
    void scrapeLeagues_throwsWhenLeaguesJsonNotFound() {
        try {
            Files.delete(tempDir.resolve("scraper").resolve("leagues.json"));
        } catch (IOException ignored) {}

        assertThrows(RuntimeException.class, () -> scraperService.scrapeLeagues(null));
    }
}
