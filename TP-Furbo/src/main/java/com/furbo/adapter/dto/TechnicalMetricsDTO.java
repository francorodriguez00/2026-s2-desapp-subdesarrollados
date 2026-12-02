package com.furbo.adapter.dto;

import java.util.List;

public record TechnicalMetricsDTO(
    long totalRequests,
    long clientErrors,
    long serverErrors,
    double clientErrorRate,
    double serverErrorRate,
    Double avgLatencyMs,
    Double p95LatencyMs,
    Double maxLatencyMs,
    List<EndpointMetricDTO> slowestEndpoints,
    List<EndpointMetricDTO> topErrorEndpoints
) {}
