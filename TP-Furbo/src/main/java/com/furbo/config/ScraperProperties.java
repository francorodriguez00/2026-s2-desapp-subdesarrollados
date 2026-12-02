package com.furbo.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.nio.file.Path;
import java.nio.file.Paths;

@ConfigurationProperties(prefix = "furbo.scraper")
public record ScraperProperties(
    String rootDir,
    String pythonCommand,
    String chromePath,
    int cdpPort,
    boolean startMinimized,
    long pageLoadTimeoutSeconds,
    long warmupSeconds,
    long leagueTimeoutMinutes
) {
    public ScraperProperties {
        if (rootDir == null || rootDir.isBlank()) rootDir = "..";
        if (pythonCommand == null || pythonCommand.isBlank()) pythonCommand = "python";
        if (chromePath == null || chromePath.isBlank()) chromePath = "C:/Program Files/Google/Chrome/Application/chrome.exe";
        if (cdpPort <= 0) cdpPort = 9222;
        if (pageLoadTimeoutSeconds <= 0) pageLoadTimeoutSeconds = 60;
        if (warmupSeconds < 0) warmupSeconds = 10;
        if (leagueTimeoutMinutes <= 0) leagueTimeoutMinutes = 30;
    }

    public Path resolvedRootDir() {
        Path p = Paths.get(rootDir);
        if (!p.isAbsolute()) {
            p = Paths.get(System.getProperty("user.dir")).resolve(rootDir).normalize();
        }
        return p;
    }
}
