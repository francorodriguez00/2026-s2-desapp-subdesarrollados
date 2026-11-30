package com.furbo.service.admin;

import com.furbo.model.enums.JobStatus;
import com.furbo.model.enums.JobType;

public record AdminJobFinishedEvent(
    String jobId,
    JobType type,
    JobStatus status,
    String detail
) {}
