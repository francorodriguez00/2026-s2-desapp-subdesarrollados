package com.furbo.service.scheduler;

import com.furbo.config.PlayersSyncSchedulerProperties;
import com.furbo.model.ScheduledRun;
import com.furbo.model.enums.JobStatus;
import com.furbo.model.enums.JobType;
import com.furbo.model.enums.QuoteTrigger;
import com.furbo.model.enums.ScheduledRunOrigin;
import com.furbo.model.enums.ScheduledRunStatus;
import com.furbo.repository.ScheduledRunRepository;
import com.furbo.service.admin.AdminJobFinishedEvent;
import com.furbo.service.admin.AdminJobService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.TaskScheduler;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.scheduling.support.CronExpression;
import org.springframework.stereotype.Component;

import java.time.*;
import java.util.List;

/**
 * Scheduler para la actualización semanal de jugadores (PLAYERS_SYNC o configurable).
 * Nota: Los reintentos programados viven en memoria. Si la app se reinicia antes de que corran,
 * se pierden, y la recuperación (catch-up) cubre ese caso si está habilitada.
 */
@Component
@ConditionalOnProperty(prefix = "furbo.scheduler.players-sync", name = "enabled", havingValue = "true")
@Slf4j
public class PlayersSyncScheduler {

    private final AdminJobService adminJobService;
    private final ScheduledRunRepository scheduledRunRepository;
    private final PlayersSyncSchedulerProperties properties;
    private final TaskScheduler taskScheduler;
    private final Clock clock;

    public PlayersSyncScheduler(
            AdminJobService adminJobService,
            ScheduledRunRepository scheduledRunRepository,
            PlayersSyncSchedulerProperties properties,
            TaskScheduler taskScheduler,
            Clock clock) {
        this.adminJobService = adminJobService;
        this.scheduledRunRepository = scheduledRunRepository;
        this.properties = properties;
        this.taskScheduler = taskScheduler;
        this.clock = clock;
    }

    public LocalDateTime lastSlot(ZonedDateTime now) {
        ZoneId zoneId = ZoneId.of(properties.zone());
        ZonedDateTime zdtNow = now.withZoneSameInstant(zoneId);
        CronExpression cron = CronExpression.parse(properties.cron());
        ZonedDateTime candidate = zdtNow.minusDays(8);
        ZonedDateTime next = cron.next(candidate);
        ZonedDateTime last = null;
        while (next != null && !next.isAfter(zdtNow)) {
            last = next;
            candidate = next;
            next = cron.next(candidate);
        }
        return last != null ? last.toLocalDateTime() : zdtNow.toLocalDateTime();
    }

    @Scheduled(cron = "${furbo.scheduler.players-sync.cron}", zone = "${furbo.scheduler.players-sync.zone}")
    public void scheduledCronJob() {
        ZonedDateTime now = ZonedDateTime.now(clock);
        LocalDateTime slot = lastSlot(now);
        attempt(slot, ScheduledRunOrigin.CRON, 1);
    }

    public void attempt(LocalDateTime slot, ScheduledRunOrigin origin, int attemptNumber) {
        JobType jobType = properties.jobType();
        boolean alreadyFulfilled = scheduledRunRepository.existsByJobTypeAndScheduledForAndStatusIn(
                jobType, slot, List.of(ScheduledRunStatus.SUCCESS, ScheduledRunStatus.SUCCESS_WITH_WARNINGS));

        if (alreadyFulfilled) {
            log.info("La ejecución programada del {} ya está cumplida con éxito.", slot);
            return;
        }

        if (attemptNumber > properties.maxAttempts()) {
            log.warn("Se agotaron los reintentos para la ejecución programada del {}", slot);
            return;
        }

        LocalDateTime startedAt = LocalDateTime.now(clock);
        ScheduledRun run = ScheduledRun.builder()
                .jobType(jobType)
                .scheduledFor(slot)
                .origin(origin)
                .attempt(attemptNumber)
                .status(ScheduledRunStatus.RUNNING)
                .startedAt(startedAt)
                .build();
        scheduledRunRepository.save(run);

        try {
            var jobDto = adminJobService.startJob(jobType, QuoteTrigger.SCHEDULED);
            run.setAdminJobId(jobDto.id());
            scheduledRunRepository.save(run);
            log.info("Intento {} ({}) para slot {} lanzado exitosamente (jobId={})", attemptNumber, origin, slot, jobDto.id());
        } catch (com.furbo.exceptions.ConflictException e) {
            run.setStatus(ScheduledRunStatus.CONFLICT);
            run.setDetail(e.getMessage());
            run.setFinishedAt(LocalDateTime.now(clock));
            scheduledRunRepository.save(run);
            log.warn("Conflicto al lanzar intento {} ({}) para slot {}: {}", attemptNumber, origin, slot, e.getMessage());
            scheduleRetry(slot, attemptNumber + 1);
        } catch (Exception e) {
            run.setStatus(ScheduledRunStatus.FAILED);
            run.setDetail(e.getMessage() != null ? e.getMessage() : "Error desconocido");
            run.setFinishedAt(LocalDateTime.now(clock));
            scheduledRunRepository.save(run);
            log.error("Error al lanzar intento {} ({}) para slot {}: {}", attemptNumber, origin, slot, e.getMessage());
            scheduleRetry(slot, attemptNumber + 1);
        }
    }

    private void scheduleRetry(LocalDateTime slot, int nextAttemptNumber) {
        if (nextAttemptNumber > properties.maxAttempts()) {
            log.warn("Se alcanzó el máximo de intentos ({}) para el slot {}. No se programarán más reintentos.", properties.maxAttempts(), slot);
            return;
        }
        Instant retryTime = Instant.now(clock).plus(Duration.ofMinutes(properties.retryIntervalMinutes()));
        taskScheduler.schedule(() -> attempt(slot, ScheduledRunOrigin.RETRY, nextAttemptNumber), retryTime);
        log.info("Reintento número {} programado para slot {} en {} minutos", nextAttemptNumber, slot, properties.retryIntervalMinutes());
    }

    @EventListener
    public void onAdminJobFinished(AdminJobFinishedEvent event) {
        if (event.type() != properties.jobType()) {
            return;
        }
        var optRun = scheduledRunRepository.findByAdminJobId(event.jobId());
        if (optRun.isEmpty()) {
            return; // manual job
        }
        ScheduledRun run = optRun.get();
        run.setFinishedAt(LocalDateTime.now(clock));
        run.setDetail(event.detail());

        if (event.status() == JobStatus.SUCCESS) {
            run.setStatus(ScheduledRunStatus.SUCCESS);
        } else if (event.status() == JobStatus.SUCCESS_WITH_WARNINGS) {
            run.setStatus(ScheduledRunStatus.SUCCESS_WITH_WARNINGS);
        } else {
            run.setStatus(ScheduledRunStatus.FAILED);
        }
        scheduledRunRepository.save(run);
        log.info("Ejecución programada (jobId={}, slot={}) finalizó con estado {}", event.jobId(), run.getScheduledFor(), run.getStatus());

        if (run.getStatus() == ScheduledRunStatus.FAILED) {
            scheduleRetry(run.getScheduledFor(), run.getAttempt() + 1);
        }
    }

    @EventListener(ApplicationReadyEvent.class)
    public void onApplicationReady() {
        // 1. Hang rows check
        List<ScheduledRun> runningRuns = scheduledRunRepository.findByStatus(ScheduledRunStatus.RUNNING);
        LocalDateTime nowFail = LocalDateTime.now(clock);
        for (ScheduledRun run : runningRuns) {
            run.setStatus(ScheduledRunStatus.FAILED);
            run.setDetail("Interrumpida por reinicio de la aplicación");
            run.setFinishedAt(nowFail);
            scheduledRunRepository.save(run);
            log.warn("Ejecución programada colgante (jobId={}, slot={}) marcada como FAILED por reinicio.", run.getAdminJobId(), run.getScheduledFor());
        }

        // 2. Catch-up check
        ZonedDateTime zdtNow = ZonedDateTime.now(clock);
        LocalDateTime slot = lastSlot(zdtNow);
        boolean fulfilled = scheduledRunRepository.existsByJobTypeAndScheduledForAndStatusIn(
                properties.jobType(), slot, List.of(ScheduledRunStatus.SUCCESS, ScheduledRunStatus.SUCCESS_WITH_WARNINGS));

        if (!fulfilled) {
            if (properties.catchUpEnabled()) {
                log.info("Ejecución programada del {} pendiente: se lanza en {} minutos", slot, properties.catchUpDelayMinutes());
                Instant catchUpTime = Instant.now(clock).plus(Duration.ofMinutes(properties.catchUpDelayMinutes()));
                taskScheduler.schedule(() -> attempt(slot, ScheduledRunOrigin.CATCH_UP, 1), catchUpTime);
            } else {
                log.info("Ejecución programada del {} pendiente; recuperación desactivada (catch-up-enabled=false)", slot);
            }
        } else {
            log.info("Ejecución programada del {} ya está cumplida.", slot);
        }

        // 3. Log next scheduled run
        try {
            CronExpression cron = CronExpression.parse(properties.cron());
            ZonedDateTime nextRun = cron.next(zdtNow);
            log.info("Próxima ejecución programada estimada: {}", nextRun);
        } catch (Exception e) {
            log.error("Error al calcular próxima ejecución programada", e);
        }
    }
}
