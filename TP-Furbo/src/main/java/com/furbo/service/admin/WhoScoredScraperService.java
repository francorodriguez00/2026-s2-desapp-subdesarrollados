package com.furbo.service.admin;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.furbo.config.ScraperProperties;
import jakarta.annotation.PreDestroy;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.io.BufferedReader;
import java.io.File;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;
import java.util.stream.Stream;

@Service
public class WhoScoredScraperService {
    private static final Logger log = LoggerFactory.getLogger(WhoScoredScraperService.class);

    private final ScraperProperties properties;
    private final ProcessRunner processRunner;
    private final RestTemplate restTemplate;

    private Process launchedChromeProcess = null;

    public WhoScoredScraperService(ScraperProperties properties, ProcessRunner processRunner, RestTemplate restTemplate) {
        this.properties = properties;
        this.processRunner = processRunner;
        this.restTemplate = restTemplate;
    }

    @PreDestroy
    public void cleanup() {
        if (launchedChromeProcess != null) {
            log.info("Cerrando Chrome lanzado por la aplicación...");
            processRunner.destroy(launchedChromeProcess);
            launchedChromeProcess = null;
        }
    }

    public ScraperResult scrapeLeagues(Consumer<String> progress) {
        Path root = properties.resolvedRootDir();
        Path scraperDir = root.resolve("scraper");
        Path leaguesJson = scraperDir.resolve("leagues.json");
        Path cacheTmp = scraperDir.resolve("cache_tmp");

        try {
            if (Files.exists(cacheTmp)) {
                try (Stream<Path> walk = Files.walk(cacheTmp)) {
                    walk.sorted(Comparator.reverseOrder())
                        .map(Path::toFile)
                        .forEach(File::delete);
                }
            }
            Files.createDirectories(cacheTmp);
        } catch (IOException e) {
            throw new RuntimeException("No se pudo preparar cache_tmp: " + e.getMessage(), e);
        }

        Map<String, Object> leaguesMap;
        try {
            ObjectMapper mapper = new ObjectMapper();
            leaguesMap = mapper.readValue(leaguesJson.toFile(), new TypeReference<>() {});
        } catch (IOException e) {
            throw new RuntimeException("No se pudo leer leagues.json: " + e.getMessage(), e);
        }

        List<String> leagueKeys = new ArrayList<>(leaguesMap.keySet());
        int port = properties.cdpPort();

        boolean reusedChrome = false;
        try {
            String versionUrl = "http://localhost:" + port + "/json/version";
            restTemplate.getForObject(versionUrl, String.class);
            reusedChrome = true;
            log.info("Chrome ya está corriendo en el puerto {}. Reusando sesión...", port);
        } catch (Exception e) {
            if (progress != null) progress.accept("Abriendo Chrome en el puerto " + port);
            log.info("Lanzando Chrome dedicado en puerto {}...", port);
            List<String> chromeCmd = new ArrayList<>();
            chromeCmd.add(properties.chromePath());
            chromeCmd.add("--remote-debugging-port=" + port);
            chromeCmd.add("--user-data-dir=" + scraperDir.resolve("chrome-profile").toAbsolutePath());
            chromeCmd.add("--no-first-run");
            chromeCmd.add("--no-default-browser-check");
            if (properties.startMinimized()) {
                chromeCmd.add("--start-minimized");
            }
            chromeCmd.add("https://www.whoscored.com");

            try {
                launchedChromeProcess = processRunner.start(chromeCmd, root);
            } catch (IOException ex) {
                throw new RuntimeException("No se pudo iniciar Chrome: " + ex.getMessage(), ex);
            }

            long timeoutMillis = TimeUnit.SECONDS.toMillis(properties.pageLoadTimeoutSeconds());
            long startTime = System.currentTimeMillis();
            boolean tabReady = false;
            String jsonUrl = "http://localhost:" + port + "/json";

            while (System.currentTimeMillis() - startTime < timeoutMillis) {
                try {
                    String json = restTemplate.getForObject(jsonUrl, String.class);
                    if (json != null && json.contains("whoscored.com")) {
                        tabReady = true;
                        break;
                    }
                } catch (Exception ignored) {}
                try { Thread.sleep(2000); } catch (InterruptedException ie) { Thread.currentThread().interrupt(); break; }
            }

            if (!tabReady) {
                cleanup();
                throw new RuntimeException("No se pudo abrir WhoScored en Chrome (puerto " + port + ")");
            }

            long warmupMillis = TimeUnit.SECONDS.toMillis(properties.warmupSeconds());
            if (warmupMillis > 0) {
                try {
                    Thread.sleep(warmupMillis);
                } catch (InterruptedException ie) {
                    Thread.currentThread().interrupt();
                }
            }
        }

        try {
            int totalFiles = 0;
            int i = 1;
            for (String key : leagueKeys) {
                if (progress != null) progress.accept("Liga " + i + "/" + leagueKeys.size() + ": " + key);
                log.info("Iniciando scraping para liga {} ({}/{})", key, i, leagueKeys.size());

                List<String> pyCmd = List.of(
                    properties.pythonCommand(),
                    "scraper/fetch_subcategories.py",
                    "--league", key,
                    "--cdp", "http://localhost:" + port,
                    "--out", "scraper/cache_tmp/" + key
                );

                Process pyProcess;
                try {
                    pyProcess = processRunner.start(pyCmd, root);
                } catch (IOException e) {
                    throw new RuntimeException("Error ejecutando python para " + key + ": " + e.getMessage(), e);
                }

                try (BufferedReader reader = new BufferedReader(new InputStreamReader(pyProcess.getInputStream(), java.nio.charset.StandardCharsets.UTF_8))) {
                    String line;
                    while ((line = reader.readLine()) != null) {
                        log.info("[scraper] {}", line);
                    }
                } catch (IOException ignored) {}

                long timeoutMinutes = properties.leagueTimeoutMinutes();
                boolean finished = pyProcess.waitFor(timeoutMinutes, TimeUnit.MINUTES);
                if (!finished) {
                    processRunner.destroy(pyProcess);
                    throw new RuntimeException("El scraping de " + key + " superó el tiempo máximo");
                }

                int exitCode = pyProcess.exitValue();
                if (exitCode != 0) {
                    throw new RuntimeException("Falló el scraping de " + key + " (código " + exitCode + ")");
                }

                Path leagueCacheTmp = cacheTmp.resolve(key);
                if (Files.exists(leagueCacheTmp)) {
                    try (Stream<Path> walk = Files.walk(leagueCacheTmp)) {
                        totalFiles += (int) walk.filter(Files::isRegularFile).count();
                    } catch (IOException ignored) {}
                }
                i++;
            }

            return new ScraperResult(leagueKeys.size(), totalFiles);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new RuntimeException("Scraping interrumpido", e);
        } finally {
            if (!reusedChrome && launchedChromeProcess != null) {
                cleanup();
            }
        }
    }

    public record ScraperResult(int leaguesCount, int totalFiles) {}
}
