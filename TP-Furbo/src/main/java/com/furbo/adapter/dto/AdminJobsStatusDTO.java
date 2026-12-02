package com.furbo.adapter.dto;

import java.util.List;

public record AdminJobsStatusDTO(
    AdminJobDTO current,
    List<AdminJobDTO> lastByType
) {}
