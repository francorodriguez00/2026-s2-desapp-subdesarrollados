package com.furbo.service.admin;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.furbo.config.ScraperProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.io.File;
import java.io.IOException;
import java.nio.file.*;
import java.util.*;
import java.util.stream.Stream;

@Service
public class CacheReplaceService {
    private static final Logger log = LoggerFactory.getLogger(CacheReplaceService.class);

    private final ScraperProperties properties;
    private static final List<String> CATEGORIES = List.of("Summary", "Offensive", "Defensive", "Passing");

    public CacheReplaceService(ScraperProperties properties) {
        this.properties = properties;
    }

    public ReplaceResult replaceCache() {
        Path root = properties.resolvedRootDir();
        Path scraperDir = root.resolve("scraper");
        Path leaguesJson = scraperDir.resolve("leagues.json");
        Path cacheTmp = scraperDir.resolve("cache_tmp");
        Path cacheDir = scraperDir.resolve("cache");
        Path cacheBackup = scraperDir.resolve("cache_backup");

        if (!Files.exists(cacheTmp)) {
            throw new RuntimeException("No existe la carpeta cache_tmp para reemplazar el cache");
        }

        Map<String, Object> leaguesMap;
        try {
            ObjectMapper mapper = new ObjectMapper();
            leaguesMap = mapper.readValue(leaguesJson.toFile(), new TypeReference<>() {});
        } catch (IOException e) {
            throw new RuntimeException("No se pudo leer leagues.json: " + e.getMessage(), e);
        }

        Set<String> leagueKeys = leaguesMap.keySet();

        // 1. Validate before touching anything
        for (String key : leagueKeys) {
            Path tmpLeagueDir = cacheTmp.resolve(key);
            if (!Files.exists(tmpLeagueDir) || !Files.isDirectory(tmpLeagueDir)) {
                throw new RuntimeException("Falta la carpeta de la liga en cache_tmp: " + key);
            }
            for (String cat : CATEGORIES) {
                Path catDir = tmpLeagueDir.resolve(cat);
                if (!Files.exists(catDir) || !Files.isDirectory(catDir)) {
                    throw new RuntimeException("Falta la categoría '" + cat + "' para la liga " + key + " en cache_tmp");
                }
                boolean hasPageJson = false;
                try (Stream<Path> files = Files.list(catDir)) {
                    hasPageJson = files.anyMatch(p -> p.getFileName().toString().startsWith("page_") && p.getFileName().toString().endsWith(".json"));
                } catch (IOException e) {
                    throw new RuntimeException("Error leyendo categoría " + cat + " para liga " + key + ": " + e.getMessage());
                }
                if (!hasPageJson) {
                    throw new RuntimeException("Faltan archivos page_*.json en la categoría '" + cat + "' de la liga " + key);
                }
            }
        }

        // 2. Perform replacement with backup
        try {
            if (Files.exists(cacheBackup)) {
                deleteRecursively(cacheBackup);
            }
            Files.createDirectories(cacheBackup);
            Files.createDirectories(cacheDir);

            List<String> movedLeagues = new ArrayList<>();
            for (String key : leagueKeys) {
                Path currentLeague = cacheDir.resolve(key);
                Path backupLeague = cacheBackup.resolve(key);
                Path newLeague = cacheTmp.resolve(key);

                if (Files.exists(currentLeague)) {
                    Files.move(currentLeague, backupLeague, StandardCopyOption.REPLACE_EXISTING);
                }
                Files.move(newLeague, currentLeague, StandardCopyOption.REPLACE_EXISTING);
                movedLeagues.add(key);
            }

            int totalFiles = 0;
            for (String key : leagueKeys) {
                Path leagueDir = cacheDir.resolve(key);
                try (Stream<Path> walk = Files.walk(leagueDir)) {
                    totalFiles += (int) walk.filter(Files::isRegularFile).count();
                }
            }

            deleteRecursively(cacheBackup);
            deleteRecursively(cacheTmp);

            log.info("Reemplazo de cache exitoso para {} ligas ({} archivos)", movedLeagues.size(), totalFiles);
            return new ReplaceResult(movedLeagues.size(), totalFiles);

        } catch (Exception e) {
            log.error("Error durante el reemplazo de cache. Restaurando backup...", e);
            try {
                if (Files.exists(cacheBackup)) {
                    try (Stream<Path> backups = Files.list(cacheBackup)) {
                        backups.forEach(backupPath -> {
                            String leagueName = backupPath.getFileName().toString();
                            Path target = cacheDir.resolve(leagueName);
                            try {
                                if (Files.exists(target)) deleteRecursively(target);
                                Files.move(backupPath, target, StandardCopyOption.REPLACE_EXISTING);
                            } catch (IOException ex) {
                                log.error("No se pudo restaurar liga {}", leagueName, ex);
                            }
                        });
                    }
                    deleteRecursively(cacheBackup);
                }
                if (Files.exists(cacheTmp)) {
                    deleteRecursively(cacheTmp);
                }
            } catch (Exception ex) {
                log.error("Error crítico restaurando backup", ex);
            }
            throw new RuntimeException("Falló el reemplazo de cache: " + e.getMessage(), e);
        }
    }

    private void deleteRecursively(Path path) throws IOException {
        if (Files.exists(path)) {
            try (Stream<Path> walk = Files.walk(path)) {
                walk.sorted(Comparator.reverseOrder())
                    .map(Path::toFile)
                    .forEach(File::delete);
            }
        }
    }

    public record ReplaceResult(int leaguesReplaced, int totalFiles) {}
}
