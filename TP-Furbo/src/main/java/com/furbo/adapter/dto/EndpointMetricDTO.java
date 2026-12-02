package com.furbo.adapter.dto;

public record EndpointMetricDTO(
    String method,
    String uri,
    long requests,
    long errors,
    double errorRate,
    Double avgLatencyMs,
    Double p95LatencyMs
) {}
