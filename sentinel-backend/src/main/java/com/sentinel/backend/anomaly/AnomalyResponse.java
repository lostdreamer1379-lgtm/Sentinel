package com.sentinel.backend.anomaly;

import com.sentinel.core.anomaly.Anomaly;

import java.time.Instant;
import java.util.List;

public record AnomalyResponse(
        String id,
        String correlationKey,
        String deviceId,
        String sensorId,
        String rule,
        String severity,
        Double observedValue,
        String expectedRange,
        Instant firstDetectedAt,
        Instant lastDetectedAt,
        String explanation,
        long occurrenceCount,
        List<String> eventIds,
        boolean active,
        Instant resolvedAt
) {
    static AnomalyResponse from(Anomaly anomaly) {
        return new AnomalyResponse(anomaly.id().toString(), anomaly.correlationKey(),
                anomaly.deviceId().toString(), anomaly.sensorId() == null ? null : anomaly.sensorId().toString(),
                anomaly.rule().name(), anomaly.severity().name(), anomaly.observedValue(), anomaly.expectedRange(),
                anomaly.firstDetectedAt(), anomaly.lastDetectedAt(), anomaly.explanation(), anomaly.occurrenceCount(),
                anomaly.eventIds().stream().map(Object::toString).toList(), anomaly.active(), anomaly.resolvedAt());
    }
}
