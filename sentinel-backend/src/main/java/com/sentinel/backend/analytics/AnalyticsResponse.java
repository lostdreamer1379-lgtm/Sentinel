package com.sentinel.backend.analytics;

import java.time.Instant;
import java.util.List;

record AnalyticsResponse(
        String window,
        Instant from,
        Instant to,
        Fleet fleet,
        Telemetry telemetry,
        Incidents incidents,
        List<SensorPoint> sensorTrends,
        List<HealthPoint> healthTrend,
        List<ProblemDevice> problematicDevices,
        List<HistoricalAnomaly> recentAnomalies,
        long historicalAnomalies,
        Processing processing) {

    record Fleet(long totalDevices, long online, long offline, long pending,
                 double averageHealthScore, List<DeviceUptime> uptime) { }
    record DeviceUptime(String deviceId, String name, double uptimePercent) { }
    record Telemetry(long totalEvents, List<CountPoint> volume) { }
    record Incidents(long total, long critical, long warning, long reopened,
                     List<CountPoint> frequency, List<CountPoint> reopenedFrequency) { }
    record CountPoint(Instant at, long count) { }
    record SensorPoint(String sensorId, String sensorName, String unit, Instant at,
                       double average, double minimum, double maximum, long count) { }
    record HealthPoint(Instant at, double averageScore) { }
    record ProblemDevice(String deviceId, String name, long activeAnomalies, long unresolvedIncidents) { }
    record HistoricalAnomaly(String id, String deviceName, String rule, String severity,
                             Instant detectedAt, String explanation, boolean active) { }
    record Processing(long submitted, long processed, long duplicate, long rejected,
                      long backpressureRejected, int queueDepth, int queueCapacity, int workerCount,
                      double averageLatencyMillis, double p95LatencyMillis, double p99LatencyMillis) { }
}
