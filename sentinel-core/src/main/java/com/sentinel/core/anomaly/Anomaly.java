package com.sentinel.core.anomaly;

import com.sentinel.core.device.DeviceId;
import com.sentinel.core.sensor.SensorId;
import com.sentinel.core.telemetry.TelemetryEventId;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * An explainable, correlated detection for one device/sensor/rule condition.
 * Repeated readings update this record and its event references rather than
 * creating an unbounded stream of duplicate anomalies.
 */
public record Anomaly(
        AnomalyId id,
        String correlationKey,
        DeviceId deviceId,
        SensorId sensorId,
        AnomalyRule rule,
        AnomalySeverity severity,
        Double observedValue,
        String expectedRange,
        Instant firstDetectedAt,
        Instant lastDetectedAt,
        String explanation,
        long occurrenceCount,
        List<TelemetryEventId> eventIds,
        boolean active,
        Instant resolvedAt
) {
    public Anomaly {
        Objects.requireNonNull(id, "id must not be null");
        if (correlationKey == null || correlationKey.isBlank()) {
            throw new IllegalArgumentException("correlationKey must not be blank");
        }
        Objects.requireNonNull(deviceId, "deviceId must not be null");
        Objects.requireNonNull(rule, "rule must not be null");
        Objects.requireNonNull(severity, "severity must not be null");
        Objects.requireNonNull(firstDetectedAt, "firstDetectedAt must not be null");
        Objects.requireNonNull(lastDetectedAt, "lastDetectedAt must not be null");
        if (explanation == null || explanation.isBlank()) {
            throw new IllegalArgumentException("explanation must not be blank");
        }
        if (occurrenceCount < 1) {
            throw new IllegalArgumentException("occurrenceCount must be positive");
        }
        eventIds = eventIds == null ? List.of() : List.copyOf(eventIds);
        if (active && resolvedAt != null) {
            throw new IllegalArgumentException("An active anomaly cannot have a resolvedAt timestamp");
        }
    }

    public static String correlationKey(DeviceId deviceId, SensorId sensorId, AnomalyRule rule) {
        return deviceId + ":" + (sensorId == null ? "device" : sensorId) + ":" + rule.name();
    }

    public static Anomaly open(String correlationKey, DeviceId deviceId, SensorId sensorId,
                               AnomalyRule rule, AnomalySeverity severity, Double observedValue,
                               String expectedRange, Instant detectedAt, String explanation,
                               TelemetryEventId eventId) {
        return new Anomaly(AnomalyId.generate(), correlationKey, deviceId, sensorId, rule, severity,
                observedValue, expectedRange, detectedAt, detectedAt, explanation, 1,
                eventId == null ? List.of() : List.of(eventId), true, null);
    }

    public Anomaly recordOccurrence(AnomalySeverity newSeverity, Double newObservedValue,
                                    Instant detectedAt, String newExplanation, TelemetryEventId eventId) {
        List<TelemetryEventId> updatedEvents = new ArrayList<>(eventIds);
        boolean newEvent = eventId != null && !updatedEvents.contains(eventId);
        if (newEvent) {
            updatedEvents.add(eventId);
        }
        AnomalySeverity updatedSeverity = severity == AnomalySeverity.CRITICAL || newSeverity == AnomalySeverity.CRITICAL
                ? AnomalySeverity.CRITICAL : AnomalySeverity.WARNING;
        return new Anomaly(id, correlationKey, deviceId, sensorId, rule, updatedSeverity,
                newObservedValue, expectedRange, firstDetectedAt, detectedAt, newExplanation,
                occurrenceCount + (newEvent ? 1 : 0), updatedEvents, true, null);
    }

    public Anomaly resolve(Instant at) {
        if (!active) {
            return this;
        }
        return new Anomaly(id, correlationKey, deviceId, sensorId, rule, severity,
                observedValue, expectedRange, firstDetectedAt, lastDetectedAt, explanation,
                occurrenceCount, eventIds, false, at);
    }
}
