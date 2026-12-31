package com.sentinel.backend.anomaly;

import com.sentinel.core.anomaly.Anomaly;
import com.sentinel.core.anomaly.AnomalyId;
import com.sentinel.core.anomaly.AnomalyRule;
import com.sentinel.core.anomaly.AnomalySeverity;
import com.sentinel.core.device.DeviceId;
import com.sentinel.core.sensor.SensorId;
import com.sentinel.core.telemetry.TelemetryEventId;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.UUID;

@Component
class AnomalyMapper {

    Anomaly toDomain(AnomalyEntity entity) {
        List<TelemetryEventId> eventIds = entity.getEventIds().stream().map(TelemetryEventId::new).toList();
        return new Anomaly(new AnomalyId(entity.getId()), entity.getCorrelationKey(),
                new DeviceId(entity.getDeviceId()),
                entity.getSensorId() == null ? null : new SensorId(entity.getSensorId()),
                toDomainRule(entity.getRule()), toDomainSeverity(entity.getSeverity()),
                entity.getObservedValue(), entity.getExpectedRange(), entity.getFirstDetectedAt(),
                entity.getLastDetectedAt(), entity.getExplanation(), entity.getOccurrenceCount(),
                eventIds, entity.isActive(), entity.getResolvedAt());
    }

    AnomalyEntity toEntity(Anomaly anomaly) {
        return new AnomalyEntity(anomaly.id().value(), anomaly.correlationKey(), anomaly.deviceId().value(),
                anomaly.sensorId() == null ? null : anomaly.sensorId().value(),
                toJpaRule(anomaly.rule()), toJpaSeverity(anomaly.severity()), anomaly.observedValue(),
                anomaly.expectedRange(), anomaly.firstDetectedAt(), anomaly.lastDetectedAt(),
                anomaly.explanation(), anomaly.occurrenceCount(), anomaly.active(), anomaly.resolvedAt(),
                anomaly.eventIds().stream().map(TelemetryEventId::value).toList());
    }

    private AnomalyRule toDomainRule(AnomalyRuleJpa value) {
        return switch (value) {
            case THRESHOLD_VIOLATION -> AnomalyRule.THRESHOLD_VIOLATION;
            case SPIKE -> AnomalyRule.SPIKE;
            case SUSTAINED_VIOLATION -> AnomalyRule.SUSTAINED_VIOLATION;
            case MISSING_HEARTBEAT -> AnomalyRule.MISSING_HEARTBEAT;
            case STALE_TELEMETRY -> AnomalyRule.STALE_TELEMETRY;
            case SENSOR_MALFUNCTION -> AnomalyRule.SENSOR_MALFUNCTION;
            case BATTERY_DEPLETION -> AnomalyRule.BATTERY_DEPLETION;
        };
    }

    private AnomalyRuleJpa toJpaRule(AnomalyRule value) {
        return switch (value) {
            case THRESHOLD_VIOLATION -> AnomalyRuleJpa.THRESHOLD_VIOLATION;
            case SPIKE -> AnomalyRuleJpa.SPIKE;
            case SUSTAINED_VIOLATION -> AnomalyRuleJpa.SUSTAINED_VIOLATION;
            case MISSING_HEARTBEAT -> AnomalyRuleJpa.MISSING_HEARTBEAT;
            case STALE_TELEMETRY -> AnomalyRuleJpa.STALE_TELEMETRY;
            case SENSOR_MALFUNCTION -> AnomalyRuleJpa.SENSOR_MALFUNCTION;
            case BATTERY_DEPLETION -> AnomalyRuleJpa.BATTERY_DEPLETION;
        };
    }

    private AnomalySeverity toDomainSeverity(AnomalySeverityJpa value) {
        return switch (value) {
            case WARNING -> AnomalySeverity.WARNING;
            case CRITICAL -> AnomalySeverity.CRITICAL;
        };
    }

    private AnomalySeverityJpa toJpaSeverity(AnomalySeverity value) {
        return switch (value) {
            case WARNING -> AnomalySeverityJpa.WARNING;
            case CRITICAL -> AnomalySeverityJpa.CRITICAL;
        };
    }
}
