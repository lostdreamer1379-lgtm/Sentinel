package com.sentinel.backend.anomaly;

public record AnomalyAlgorithmMetrics(
        AnomalySchedulingAlgorithm algorithm,
        long sampleCount,
        double estimatedAverageWaitMillis,
        double estimatedP95WaitMillis,
        double estimatedCriticalP95WaitMillis,
        double estimatedWarningP95WaitMillis,
        double estimatedThroughputPerMinute,
        double efficiencyScore
) {
}
