package com.sentinel.backend.anomaly;

public record AnomalyActiveAlgorithmMetrics(
        AnomalySchedulingAlgorithm algorithm,
        long completedSamples,
        long successfulSamples,
        long failedSamples,
        double averageQueueWaitMillis,
        double p95QueueWaitMillis,
        double averageProcessingMillis,
        double p95ProcessingMillis,
        double throughputPerMinute
) {
}
