package com.furbo.repository;

import com.furbo.config.TestcontainersConfig;
import com.furbo.model.ScheduledRun;
import com.furbo.model.enums.JobType;
import com.furbo.model.enums.ScheduledRunOrigin;
import com.furbo.model.enums.ScheduledRunStatus;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.context.annotation.Import;

import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import(TestcontainersConfig.class)
public class ScheduledRunRepositoryTest {

    @Autowired
    private ScheduledRunRepository scheduledRunRepository;

    @Test
    void testRepositoryQueries() {
        LocalDateTime scheduledFor = LocalDateTime.of(2026, 12, 3, 3, 0);
        ScheduledRun run = ScheduledRun.builder()
                .jobType(JobType.PLAYERS_SYNC)
                .scheduledFor(scheduledFor)
                .origin(ScheduledRunOrigin.CRON)
                .attempt(1)
                .adminJobId("job-123")
                .status(ScheduledRunStatus.SUCCESS)
                .startedAt(LocalDateTime.now())
                .finishedAt(LocalDateTime.now())
                .build();

        scheduledRunRepository.save(run);

        boolean exists = scheduledRunRepository.existsByJobTypeAndScheduledForAndStatusIn(
                JobType.PLAYERS_SYNC, scheduledFor, List.of(ScheduledRunStatus.SUCCESS, ScheduledRunStatus.SUCCESS_WITH_WARNINGS)
        );
        assertThat(exists).isTrue();

        var foundByAdminJobId = scheduledRunRepository.findByAdminJobId("job-123");
        assertThat(foundByAdminJobId).isPresent();

        var runningList = scheduledRunRepository.findByStatus(ScheduledRunStatus.RUNNING);
        assertThat(runningList).isEmpty();
    }
}
