package com.furbo.adapter.dto;

import com.furbo.service.admin.JobStatus;
import com.furbo.service.admin.JobStepType;

import java.time.LocalDateTime;

public record JobStepDTO(
    JobStepType type,
    String description,
    JobStatus status,
    String detail,
    LocalDateTime startedAt,
    LocalDateTime finishedAt
) {}
