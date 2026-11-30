package com.furbo.unit.service.scheduler;

import com.furbo.config.PlayersSyncSchedulerProperties;
import com.furbo.exceptions.ConflictException;
import com.furbo.model.ScheduledRun;
import com.furbo.model.enums.*;
import com.furbo.repository.ScheduledRunRepository;
import com.furbo.service.admin.AdminJobFinishedEvent;
import com.furbo.service.admin.AdminJobService;
import com.furbo.service.scheduler.PlayersSyncScheduler;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.scheduling.TaskScheduler;

import java.time.*;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class PlayersSyncSchedulerTest {

    @Mock private AdminJobService adminJobService;
    @Mock private ScheduledRunRepository scheduledRunRepository;
    @Mock private TaskScheduler taskScheduler;

    private PlayersSyncScheduler scheduler;
    private PlayersSyncSchedulerProperties properties;
    private Clock clock;
    private ZoneId zoneId;

    @BeforeEach
    void setUp() {
        zoneId = ZoneId.of("America/Argentina/Buenos_Aires");
        // Fixed clock at Thursday Dec 4, 2026 03:00:00
        Instant fixedInstant = LocalDateTime.of(2026, 12, 4, 3, 0).atZone(zoneId).toInstant();
        clock = Clock.fixed(fixedInstant, zoneId);

        properties = new PlayersSyncSchedulerProperties(
                true,
                "0 0 3 * * THU",
                "America/Argentina/Buenos_Aires",
                JobType.PLAYERS_SYNC,
                false,
                3,
                15,
                5
        );

        scheduler = new PlayersSyncScheduler(adminJobService, scheduledRunRepository, properties, taskScheduler, clock);
    }

    @Test
    void testLastSlotCalculation() {
        ZonedDateTime monDec1 = LocalDateTime.of(2026, 12, 1, 10, 0).atZone(zoneId);
        LocalDateTime slot1 = scheduler.lastSlot(monDec1);
        assertThat(slot1).isEqualTo(LocalDateTime.of(2026, 11, 26, 3, 0));

        ZonedDateTime thuDec3Before = LocalDateTime.of(2026, 12, 3, 2, 59).atZone(zoneId);
        LocalDateTime slot2 = scheduler.lastSlot(thuDec3Before);
        assertThat(slot2).isEqualTo(LocalDateTime.of(2026, 11, 26, 3, 0));

        ZonedDateTime thuDec3At = LocalDateTime.of(2026, 12, 3, 3, 0).atZone(zoneId);
        LocalDateTime slot3 = scheduler.lastSlot(thuDec3At);
        assertThat(slot3).isEqualTo(LocalDateTime.of(2026, 12, 3, 3, 0));
    }

    @Test
    void attempt_AlreadyFulfilled_DoesNothing() {
        LocalDateTime slot = LocalDateTime.of(2026, 12, 4, 3, 0);
        when(scheduledRunRepository.existsByJobTypeAndScheduledForAndStatusIn(
                eq(JobType.PLAYERS_SYNC), eq(slot), any())).thenReturn(true);

        scheduler.attempt(slot, ScheduledRunOrigin.CRON, 1);

        verify(adminJobService, never()).startJob(any(), any());
        verify(scheduledRunRepository, never()).save(any());
    }

    @Test
    void attempt_Success_LaunchesJob() {
        LocalDateTime slot = LocalDateTime.of(2026, 12, 4, 3, 0);
        when(scheduledRunRepository.existsByJobTypeAndScheduledForAndStatusIn(
                eq(JobType.PLAYERS_SYNC), eq(slot), any())).thenReturn(false);
        when(adminJobService.startJob(eq(JobType.PLAYERS_SYNC), eq(QuoteTrigger.SCHEDULED)))
                .thenReturn(new com.furbo.adapter.dto.AdminJobDTO("job-1", JobType.PLAYERS_SYNC, "desc", JobStatus.RUNNING, LocalDateTime.now(), null, List.of()));

        scheduler.attempt(slot, ScheduledRunOrigin.CRON, 1);

        verify(adminJobService).startJob(eq(JobType.PLAYERS_SYNC), eq(QuoteTrigger.SCHEDULED));
        verify(scheduledRunRepository, atLeastOnce()).save(any(ScheduledRun.class));
    }

    @Test
    void attempt_Conflict_SchedulesRetry() {
        LocalDateTime slot = LocalDateTime.of(2026, 12, 4, 3, 0);
        when(scheduledRunRepository.existsByJobTypeAndScheduledForAndStatusIn(
                eq(JobType.PLAYERS_SYNC), eq(slot), any())).thenReturn(false);
        when(adminJobService.startJob(eq(JobType.PLAYERS_SYNC), eq(QuoteTrigger.SCHEDULED)))
                .thenThrow(new ConflictException("Proceso en curso"));

        scheduler.attempt(slot, ScheduledRunOrigin.CRON, 1);

        verify(taskScheduler).schedule(any(Runnable.class), any(Instant.class));
        verify(scheduledRunRepository, atLeastOnce()).save(any(ScheduledRun.class));
    }

    @Test
    void onAdminJobFinished_Success_UpdatesRun() {
        LocalDateTime slot = LocalDateTime.of(2026, 12, 4, 3, 0);
        ScheduledRun run = ScheduledRun.builder()
                .id(1L)
                .jobType(JobType.PLAYERS_SYNC)
                .scheduledFor(slot)
                .origin(ScheduledRunOrigin.CRON)
                .attempt(1)
                .adminJobId("job-1")
                .status(ScheduledRunStatus.RUNNING)
                .build();

        when(scheduledRunRepository.findByAdminJobId("job-1")).thenReturn(Optional.of(run));

        scheduler.onAdminJobFinished(new AdminJobFinishedEvent("job-1", JobType.PLAYERS_SYNC, JobStatus.SUCCESS, null));

        assertThat(run.getStatus()).isEqualTo(ScheduledRunStatus.SUCCESS);
        verify(taskScheduler, never()).schedule(any(Runnable.class), any(Instant.class));
    }

    @Test
    void onAdminJobFinished_Failed_SchedulesRetry() {
        LocalDateTime slot = LocalDateTime.of(2026, 12, 4, 3, 0);
        ScheduledRun run = ScheduledRun.builder()
                .id(1L)
                .jobType(JobType.PLAYERS_SYNC)
                .scheduledFor(slot)
                .origin(ScheduledRunOrigin.CRON)
                .attempt(1)
                .adminJobId("job-1")
                .status(ScheduledRunStatus.RUNNING)
                .build();

        when(scheduledRunRepository.findByAdminJobId("job-1")).thenReturn(Optional.of(run));

        scheduler.onAdminJobFinished(new AdminJobFinishedEvent("job-1", JobType.PLAYERS_SYNC, JobStatus.FAILED, "Error step"));

        assertThat(run.getStatus()).isEqualTo(ScheduledRunStatus.FAILED);
        verify(taskScheduler).schedule(any(Runnable.class), any(Instant.class));
    }

    @Test
    void onApplicationReady_HangingRunsMarkedFailed() {
        ScheduledRun hanging = ScheduledRun.builder()
                .id(1L)
                .jobType(JobType.PLAYERS_SYNC)
                .status(ScheduledRunStatus.RUNNING)
                .build();

        when(scheduledRunRepository.findByStatus(ScheduledRunStatus.RUNNING)).thenReturn(List.of(hanging));
        when(scheduledRunRepository.existsByJobTypeAndScheduledForAndStatusIn(any(), any(), any())).thenReturn(true);

        scheduler.onApplicationReady();

        assertThat(hanging.getStatus()).isEqualTo(ScheduledRunStatus.FAILED);
        assertThat(hanging.getDetail()).contains("Interrumpida");
    }
}
