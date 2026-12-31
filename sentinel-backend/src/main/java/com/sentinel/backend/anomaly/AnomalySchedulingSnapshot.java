package com.sentinel.backend.anomaly;

import java.time.Instant;
import java.util.List;

public record AnomalySchedulingSnapshot(
        AnomalySchedulingMode mode,
        AnomalySchedulingAlgorithm selectedAlgorithm,
        AnomalyActiveAlgorithmMetrics activeAlgorithmMetrics,
        int queueDepth,
        int queueCapacity,
        long submitted,
        long processed,
        long failed,
        long synchronousFallbacks,
        double averageQueueWaitMillis,
        double p95QueueWaitMillis,
        double averageProcessingMillis,
        double p95ProcessingMillis,
        double throughputPerMinute,
        long windowSampleCount,
        AnomalySchedulingAlgorithm adaptiveCandidate,
        int consecutiveCandidateWindows,
        Instant lastSwitchAt,
        List<AnomalyAlgorithmMetrics> algorithms
) {
}
