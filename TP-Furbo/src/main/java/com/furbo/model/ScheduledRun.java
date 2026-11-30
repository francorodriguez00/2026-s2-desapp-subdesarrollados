package com.furbo.model;

import com.furbo.model.enums.JobType;
import com.furbo.model.enums.ScheduledRunOrigin;
import com.furbo.model.enums.ScheduledRunStatus;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Entity
@Table(name = "scheduled_run", indexes = {
    @Index(columnList = "jobType, scheduledFor")
})
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ScheduledRun {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    private JobType jobType;

    private LocalDateTime scheduledFor;

    @Enumerated(EnumType.STRING)
    private ScheduledRunOrigin origin;

    private int attempt;

    private String adminJobId;

    @Enumerated(EnumType.STRING)
    private ScheduledRunStatus status;

    @Column(length = 1000)
    private String detail;

    private LocalDateTime startedAt;

    private LocalDateTime finishedAt;
}
