package com.furbo.service.admin;

import com.furbo.adapter.dto.AdminJobDTO;
import com.furbo.adapter.dto.AdminJobsStatusDTO;
import com.furbo.adapter.dto.JobStepDTO;
import com.furbo.config.ScraperProperties;
import com.furbo.exceptions.ConflictException;
import com.furbo.model.enums.JobStatus;
import com.furbo.model.enums.JobStepType;
import com.furbo.model.enums.JobType;
import com.furbo.service.PlayerService;
import com.furbo.service.QuotationService;
import com.furbo.service.WhoScoredImportService;
import com.furbo.service.matching.PlayerLinkService;
import com.furbo.model.enums.QuoteTrigger;
import com.furbo.adapter.dto.RelinkSummaryDTO;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.core.task.TaskExecutor;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

@Service
@Slf4j
public class AdminJobService {

    private final TaskExecutor taskExecutor;
    private final PlayerService playerService;
    private final WhoScoredScraperService scraperService;
    private final CacheReplaceService cacheReplaceService;
    private final WhoScoredImportService importService;
    private final QuotationService quotationService;
    private final PlayerLinkService playerLinkService;
    private final ScraperProperties scraperProperties;
    private final ApplicationEventPublisher eventPublisher;

    private JobExecution currentJob = null;
    private final Map<JobType, JobExecution> lastFinishedJobs = new ConcurrentHashMap<>();

    public AdminJobService(
            @Qualifier("adminJobExecutor") TaskExecutor taskExecutor,
            PlayerService playerService,
            WhoScoredScraperService scraperService,
            CacheReplaceService cacheReplaceService,
            WhoScoredImportService importService,
            QuotationService quotationService,
            PlayerLinkService playerLinkService,
            ScraperProperties scraperProperties,
            ApplicationEventPublisher eventPublisher) {
        this.taskExecutor = taskExecutor;
        this.playerService = playerService;
        this.scraperService = scraperService;
        this.cacheReplaceService = cacheReplaceService;
        this.importService = importService;
        this.quotationService = quotationService;
        this.playerLinkService = playerLinkService;
        this.scraperProperties = scraperProperties;
        this.eventPublisher = eventPublisher;
    }

    public synchronized AdminJobDTO startJob(JobType type) {
        QuoteTrigger defaultTrigger = (type == JobType.RECALCULATE) ? QuoteTrigger.MANUAL : QuoteTrigger.STATS_UPDATE;
        return startJob(type, defaultTrigger);
    }

    public synchronized AdminJobDTO startJob(JobType type, QuoteTrigger recalcTrigger) {
        if (currentJob != null && currentJob.status == JobStatus.RUNNING) {
            JobStepExecution activeStep = currentJob.steps.stream()
                    .filter(s -> s.status == JobStatus.RUNNING)
                    .findFirst()
                    .orElse(null);
            String stepDesc = activeStep != null ? activeStep.type.getDescription() : "inicializando";
            throw new ConflictException(String.format("Ya hay un proceso en curso: %s (paso: %s)", 
                currentJob.type.getDescription(), stepDesc));
        }

        List<JobStepExecution> stepExecutions = type.getSteps().stream()
                .map(stepType -> new JobStepExecution(stepType, stepType.getDescription(), JobStatus.PENDING, null, null, null))
                .collect(Collectors.toList());

        currentJob = new JobExecution(
                UUID.randomUUID().toString(),
                type,
                type.getDescription(),
                JobStatus.RUNNING,
                LocalDateTime.now(),
                null,
                stepExecutions
        );

        log.info("Iniciando job {} (id={}) con trigger {}", type, currentJob.id, recalcTrigger);

        AdminJobDTO dtoToReturn = currentJob.toDTO();

        taskExecutor.execute(() -> runJobAsync(recalcTrigger));

        return dtoToReturn;
    }

    public synchronized AdminJobsStatusDTO getStatus() {
        AdminJobDTO currentDto = currentJob != null ? currentJob.toDTO() : null;
        List<AdminJobDTO> lastList = lastFinishedJobs.values().stream()
                .map(JobExecution::toDTO)
                .sorted(Comparator.comparing(AdminJobDTO::finishedAt, Comparator.nullsLast(Comparator.reverseOrder())))
                .collect(Collectors.toList());
        return new AdminJobsStatusDTO(currentDto, lastList);
    }

    private void runJobAsync(QuoteTrigger trigger) {
        JobExecution job = currentJob;
        if (job == null) return;

        boolean hasWarnings = false;
        boolean failed = false;

        for (JobStepExecution step : job.steps) {
            if (failed) {
                step.status = JobStatus.SKIPPED;
                continue;
            }

            step.status = JobStatus.RUNNING;
            step.startedAt = LocalDateTime.now();
            log.info("Iniciando paso {} del job {}", step.type, job.type);

            try {
                StepResult result = executeStep(step.type, msg -> step.detail = msg, trigger);
                step.finishedAt = LocalDateTime.now();
                step.detail = result.detail();

                if (result.status() == JobStatus.SUCCESS_WITH_WARNINGS) {
                    step.status = JobStatus.SUCCESS_WITH_WARNINGS;
                    hasWarnings = true;
                    log.warn("Paso {} terminó con advertencias: {}", step.type, step.detail);
                } else {
                    step.status = JobStatus.SUCCESS;
                    log.info("Paso {} finalizó con éxito: {}", step.type, step.detail);
                }
            } catch (Exception e) {
                step.finishedAt = LocalDateTime.now();
                step.status = JobStatus.FAILED;
                step.detail = e.getMessage() != null ? e.getMessage() : "Error desconocido";
                failed = true;
                log.error("Paso {} falló en job {}: {}", step.type, job.type, e.getMessage(), e);
            }
        }

        job.finishedAt = LocalDateTime.now();
        if (failed) {
            job.status = JobStatus.FAILED;
            log.error("Job {} falló", job.type);
        } else if (hasWarnings) {
            job.status = JobStatus.SUCCESS_WITH_WARNINGS;
            log.warn("Job {} finalizó con advertencias", job.type);
        } else {
            job.status = JobStatus.SUCCESS;
            log.info("Job {} finalizó con éxito", job.type);
        }

        String failDetail = job.steps.stream()
                .filter(s -> s.status == JobStatus.FAILED)
                .map(s -> s.detail)
                .findFirst()
                .orElse(null);

        synchronized (this) {
            lastFinishedJobs.put(job.type, job);
            currentJob = null;
        }

        eventPublisher.publishEvent(new AdminJobFinishedEvent(job.id, job.type, job.status, failDetail));
    }

    private StepResult executeStep(JobStepType stepType, java.util.function.Consumer<String> progress, QuoteTrigger trigger) {
        return switch (stepType) {
            case FOOTBALL_DATA -> {
                PlayerService.PlayerFetchResult res = playerService.fetchAndSavePlayers(progress);
                if (res.errorLeagues().size() == 5) {
                    throw new RuntimeException("No se pudo traer ninguna liga de football-data");
                }
                String detail = String.format("Nuevos: %d · Actualizados: %d", res.newCount(), res.updatedCount());
                JobStatus status = JobStatus.SUCCESS;
                if (!res.errorLeagues().isEmpty()) {
                    detail += " · Ligas con error: " + String.join(", ", res.errorLeagues());
                    status = JobStatus.SUCCESS_WITH_WARNINGS;
                }
                yield new StepResult(status, detail);
            }
            case WHOSCORED_SCRAPING -> {
                WhoScoredScraperService.ScraperResult res = scraperService.scrapeLeagues(progress);
                String detail = res.leaguesCount() + " ligas descargadas · " + res.totalFiles() + " archivos";
                yield new StepResult(JobStatus.SUCCESS, detail);
            }
            case CACHE_REPLACE -> {
                CacheReplaceService.ReplaceResult res = cacheReplaceService.replaceCache();
                String detail = "Reemplazadas " + res.leaguesReplaced() + " ligas (" + res.totalFiles() + " archivos)";
                yield new StepResult(JobStatus.SUCCESS, detail);
            }
            case WHOSCORED_IMPORT -> {
                String cacheDir = scraperProperties.resolvedRootDir().resolve("scraper/cache").toString();
                WhoScoredImportService.ImportResult res = importService.importLeague(cacheDir);
                if (res.filesRead() == 0) {
                    throw new RuntimeException("No se encontraron archivos de WhoScored en " + cacheDir);
                }
                String detail = String.format("Nuevas: %d · Actualizadas: %d · Sin cambios: %d", 
                    res.newFiles(), res.updated(), res.unchanged());
                yield new StepResult(JobStatus.SUCCESS, detail);
            }
            case RECALCULATE -> {
                QuotationService.RecalculateResult res = quotationService.recalculateAll(trigger);
                String detail = String.format("Cotizados: %d · Sin cambios: %d · Sin vínculo: %d",
                    res.quotedCount(), res.skippedCount(), res.discardedNullIdCount());
                yield new StepResult(JobStatus.SUCCESS, detail);
            }
            case RELINK -> {
                RelinkSummaryDTO s = playerLinkService.relinkAll();
                int nuevos = s.legacyCreated() + s.exactName() + s.exactTeam() + s.fuzzyTeam();
                String detail = String.format("Ya vinculados: %d · Nuevos: %d · Revisión: %d · Conflictos: %d · Sin pareja: %d",
                    s.alreadyLinked(), nuevos, s.reviewPending(), s.conflicts(), s.unmatched());
                yield new StepResult(JobStatus.SUCCESS, detail);
            }
        };
    }

    private record StepResult(JobStatus status, String detail) {}

    private static class JobExecution {
        String id;
        JobType type;
        String description;
        JobStatus status;
        LocalDateTime startedAt;
        LocalDateTime finishedAt;
        List<JobStepExecution> steps;

        JobExecution(String id, JobType type, String description, JobStatus status,
                     LocalDateTime startedAt, LocalDateTime finishedAt, List<JobStepExecution> steps) {
            this.id = id;
            this.type = type;
            this.description = description;
            this.status = status;
            this.startedAt = startedAt;
            this.finishedAt = finishedAt;
            this.steps = steps;
        }

        synchronized AdminJobDTO toDTO() {
            List<JobStepDTO> stepDTOs = steps.stream()
                    .map(s -> new JobStepDTO(s.type, s.description, s.status, s.detail, s.startedAt, s.finishedAt))
                    .collect(Collectors.toList());
            return new AdminJobDTO(id, type, description, status, startedAt, finishedAt, stepDTOs);
        }
    }

    private static class JobStepExecution {
        JobStepType type;
        String description;
        JobStatus status;
        String detail;
        LocalDateTime startedAt;
        LocalDateTime finishedAt;

        JobStepExecution(JobStepType type, String description, JobStatus status, String detail,
                         LocalDateTime startedAt, LocalDateTime finishedAt) {
            this.type = type;
            this.description = description;
            this.status = status;
            this.detail = detail;
            this.startedAt = startedAt;
            this.finishedAt = finishedAt;
        }
    }
}
