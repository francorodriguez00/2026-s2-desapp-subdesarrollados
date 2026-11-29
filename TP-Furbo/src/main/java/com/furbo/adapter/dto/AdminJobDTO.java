package com.furbo.adapter.dto;

import com.furbo.model.enums.JobStatus;
import com.furbo.model.enums.JobType;

import java.time.LocalDateTime;
import java.util.List;

public record AdminJobDTO(
    String id,
    JobType type,
    String description,
    JobStatus status,
    LocalDateTime startedAt,
    LocalDateTime finishedAt,
    List<JobStepDTO> steps
) {}
