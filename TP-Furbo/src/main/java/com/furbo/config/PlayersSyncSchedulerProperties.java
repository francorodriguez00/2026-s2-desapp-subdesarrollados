package com.furbo.config;

import com.furbo.model.enums.JobType;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "furbo.scheduler.players-sync")
public record PlayersSyncSchedulerProperties(
    boolean enabled,
    String cron,
    String zone,
    JobType jobType,
    boolean catchUpEnabled,
    long catchUpDelayMinutes,
    long retryIntervalMinutes,
    int maxAttempts
) {
    public PlayersSyncSchedulerProperties {
        if (cron == null || cron.isBlank()) cron = "0 0 3 * * THU";
        if (zone == null || zone.isBlank()) zone = "America/Argentina/Buenos_Aires";
        if (jobType == null) jobType = JobType.PLAYERS_SYNC;
        if (catchUpDelayMinutes <= 0) catchUpDelayMinutes = 3;
        if (retryIntervalMinutes <= 0) retryIntervalMinutes = 15;
        if (maxAttempts <= 0) maxAttempts = 5;
    }
}
