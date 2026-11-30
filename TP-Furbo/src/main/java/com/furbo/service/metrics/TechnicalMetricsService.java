package com.furbo.service.metrics;

import com.furbo.adapter.dto.EndpointMetricDTO;
import com.furbo.adapter.dto.TechnicalMetricsDTO;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import io.micrometer.core.instrument.distribution.CountAtBucket;
import io.micrometer.core.instrument.distribution.HistogramSnapshot;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

@Service
public class TechnicalMetricsService {

    private final MeterRegistry meterRegistry;

    public TechnicalMetricsService(MeterRegistry meterRegistry) {
        this.meterRegistry = meterRegistry;
    }

    public TechnicalMetricsDTO getTechnicalMetrics() {
        Collection<Timer> allTimers = meterRegistry.find("http.server.requests").timers();
        List<Timer> timers = allTimers.stream()
                .filter(t -> {
                    String uri = t.getId().getTag("uri");
                    return uri == null || !uri.startsWith("/actuator");
                })
                .toList();

        long totalRequests = 0;
        long clientErrors = 0;
        long serverErrors = 0;
        double totalTimeMs = 0;
        double maxLatencyMs = 0.0;
        boolean hasMax = false;

        Map<String, EndpointAccumulator> endpointMap = new HashMap<>();

        for (Timer t : timers) {
            long count = t.count();
            if (count == 0) continue;
            totalRequests += count;

            String status = t.getId().getTag("status");
            String outcome = t.getId().getTag("outcome");
            String method = t.getId().getTag("method");
            String uri = t.getId().getTag("uri");

            if (uri == null) uri = "UNKNOWN";
            if (method == null) method = "GET";

            boolean isClientErr = isClientError(status, outcome);
            boolean isServerErr = isServerError(status, outcome);

            if (isClientErr) clientErrors += count;
            if (isServerErr) serverErrors += count;

            double timeMs = t.totalTime(TimeUnit.MILLISECONDS);
            totalTimeMs += timeMs;

            double maxMs = t.max(TimeUnit.MILLISECONDS);
            if (maxMs > 0) {
                if (!hasMax || maxMs > maxLatencyMs) {
                    maxLatencyMs = maxMs;
                    hasMax = true;
                }
            }

            String endpointKey = method + " " + uri;
            String finalMethod = method;
            String finalUri = uri;
            EndpointAccumulator acc = endpointMap.computeIfAbsent(endpointKey, k -> new EndpointAccumulator(finalMethod, finalUri));
            acc.requests += count;
            if (isClientErr || isServerErr) {
                acc.errors += count;
            }
            acc.totalTimeMs += timeMs;
            acc.timers.add(t);
        }

        double clientErrorRate = totalRequests > 0 ? round2((clientErrors * 100.0) / totalRequests) : 0.0;
        double serverErrorRate = totalRequests > 0 ? round2((serverErrors * 100.0) / totalRequests) : 0.0;
        Double avgLatencyMs = totalRequests > 0 ? round1(totalTimeMs / totalRequests) : null;
        Double globalP95 = calculateP95(timers);
        Double finalMaxLatencyMs = hasMax ? round1(maxLatencyMs) : null;

        List<EndpointMetricDTO> endpointDTOs = new ArrayList<>();
        for (EndpointAccumulator acc : endpointMap.values()) {
            double errRate = acc.requests > 0 ? round2((acc.errors * 100.0) / acc.requests) : 0.0;
            Double avgLat = acc.requests > 0 ? round1(acc.totalTimeMs / acc.requests) : null;
            Double p95Lat = calculateP95(acc.timers);
            endpointDTOs.add(new EndpointMetricDTO(acc.method, acc.uri, acc.requests, acc.errors, errRate, avgLat, p95Lat));
        }

        List<EndpointMetricDTO> slowestEndpoints = endpointDTOs.stream()
                .filter(e -> e.requests() >= 5 && e.avgLatencyMs() != null)
                .sorted(Comparator.comparing(EndpointMetricDTO::avgLatencyMs).reversed())
                .limit(5)
                .toList();

        List<EndpointMetricDTO> topErrorEndpoints = endpointDTOs.stream()
                .filter(e -> e.errors() >= 1)
                .sorted(Comparator.comparing(EndpointMetricDTO::errors).reversed())
                .limit(5)
                .toList();

        return new TechnicalMetricsDTO(
                totalRequests,
                clientErrors,
                serverErrors,
                clientErrorRate,
                serverErrorRate,
                avgLatencyMs,
                globalP95,
                finalMaxLatencyMs,
                slowestEndpoints,
                topErrorEndpoints
        );
    }

    private boolean isClientError(String status, String outcome) {
        if ("CLIENT_ERROR".equalsIgnoreCase(outcome)) return true;
        if (status != null && status.startsWith("4")) return true;
        return false;
    }

    private boolean isServerError(String status, String outcome) {
        if ("SERVER_ERROR".equalsIgnoreCase(outcome)) return true;
        if (status != null && status.startsWith("5")) return true;
        return false;
    }

    public Double calculateP95(Collection<Timer> timers) {
        TreeMap<Double, Long> bucketCounts = new TreeMap<>();
        long totalCount = 0;
        for (Timer t : timers) {
            long c = t.count();
            if (c == 0) continue;
            totalCount += c;
            HistogramSnapshot snapshot = t.takeSnapshot();
            for (CountAtBucket b : snapshot.histogramCounts()) {
                double boundaryMs = b.bucket() * 1000.0;
                bucketCounts.merge(boundaryMs, (long) b.count(), Long::sum);
            }
        }
        if (totalCount == 0 || bucketCounts.isEmpty()) return null;

        long target = (long) Math.ceil(0.95 * totalCount);
        for (Map.Entry<Double, Long> entry : bucketCounts.entrySet()) {
            if (entry.getValue() >= target) {
                return round1(entry.getKey());
            }
        }
        return round1(bucketCounts.lastKey());
    }

    private double round2(double val) {
        return Math.round(val * 100.0) / 100.0;
    }

    private double round1(double val) {
        return Math.round(val * 10.0) / 10.0;
    }

    private static class EndpointAccumulator {
        String method;
        String uri;
        long requests;
        long errors;
        double totalTimeMs;
        List<Timer> timers = new ArrayList<>();

        EndpointAccumulator(String method, String uri) {
            this.method = method;
            this.uri = uri;
        }
    }
}
