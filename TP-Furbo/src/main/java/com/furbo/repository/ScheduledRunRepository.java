package com.furbo.repository;

import com.furbo.model.ScheduledRun;
import com.furbo.model.enums.JobType;
import com.furbo.model.enums.ScheduledRunStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface ScheduledRunRepository extends JpaRepository<ScheduledRun, Long> {

    boolean existsByJobTypeAndScheduledForAndStatusIn(JobType jobType, LocalDateTime scheduledFor, List<ScheduledRunStatus> statuses);

    Optional<ScheduledRun> findByAdminJobId(String adminJobId);

    List<ScheduledRun> findByStatus(ScheduledRunStatus status);

    List<ScheduledRun> findByJobTypeAndStatus(JobType jobType, ScheduledRunStatus status);
}
