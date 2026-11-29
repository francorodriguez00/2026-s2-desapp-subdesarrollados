package com.furbo.adapter.dto;

import com.furbo.model.enums.JobStatus;
import com.furbo.model.enums.JobStepType;

import java.time.LocalDateTime;

public record JobStepDTO(
    JobStepType type,
    String description,
    JobStatus status,
    String detail,
    LocalDateTime startedAt,
    LocalDateTime finishedAt
) {}
