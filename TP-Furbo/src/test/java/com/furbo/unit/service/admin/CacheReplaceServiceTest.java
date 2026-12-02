package com.furbo.unit.service.admin;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.furbo.config.ScraperProperties;
import com.furbo.service.admin.CacheReplaceService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class CacheReplaceServiceTest {

    private ScraperProperties properties;
    private CacheReplaceService cacheReplaceService;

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

        cacheReplaceService = new CacheReplaceService(properties);
    }

    @Test
    void replaceCache_throwsWhenCacheTmpMissing() {
        assertThrows(RuntimeException.class, () -> cacheReplaceService.replaceCache());
    }

    @Test
    void replaceCache_success() throws Exception {
        Path cacheTmp = tempDir.resolve("scraper").resolve("cache_tmp");
        Path leagueTmp = cacheTmp.resolve("Premier-League");
        for (String cat : List.of("Summary", "Offensive", "Defensive", "Passing")) {
            Path catDir = leagueTmp.resolve(cat);
            Files.createDirectories(catDir);
            Files.writeString(catDir.resolve("page_1.json"), "{}");
        }

        CacheReplaceService.ReplaceResult result = cacheReplaceService.replaceCache();
        assertNotNull(result);
        assertEquals(1, result.leaguesReplaced());
        assertTrue(result.totalFiles() > 0);
    }

    @Test
    void replaceCache_triggersBackupRestorationOnFailure() throws Exception {
        Path cacheTmp = tempDir.resolve("scraper").resolve("cache_tmp");
        Path leagueTmp = cacheTmp.resolve("Premier-League");
        for (String cat : List.of("Summary", "Offensive", "Defensive", "Passing")) {
            Path catDir = leagueTmp.resolve(cat);
            Files.createDirectories(catDir);
            Files.writeString(catDir.resolve("page_1.json"), "{}");
        }
        Path cacheDir = tempDir.resolve("scraper").resolve("cache");
        Files.writeString(cacheDir, "blocking file");

        assertThrows(RuntimeException.class, () -> cacheReplaceService.replaceCache());
    }
}
