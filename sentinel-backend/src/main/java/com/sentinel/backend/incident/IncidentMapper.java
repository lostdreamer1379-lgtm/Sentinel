package com.sentinel.backend.incident;

import com.sentinel.core.anomaly.AnomalyId;
import com.sentinel.core.device.DeviceId;
import com.sentinel.core.incident.Incident;
import com.sentinel.core.incident.IncidentId;
import com.sentinel.core.incident.IncidentSeverity;
import com.sentinel.core.incident.IncidentStatus;
import com.sentinel.core.sensor.SensorId;
import com.sentinel.core.telemetry.TelemetryEventId;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
class IncidentMapper {

    Incident toDomain(IncidentEntity entity) {
        List<Incident.Comment> comments = entity.getComments().stream()
                .map(value -> new Incident.Comment(value.getId(), value.getAuthor(), value.getMessage(), value.getCreatedAt()))
                .toList();
        List<Incident.HistoryEntry> history = entity.getHistory().stream()
                .map(value -> new Incident.HistoryEntry(value.getId(), value.getAction(), value.getActor(),
                        value.getNote(), value.getOccurredAt()))
                .toList();
        return Incident.reconstruct(new IncidentId(entity.getId()), entity.getCorrelationKey(),
                new DeviceId(entity.getDeviceId()), entity.getSensorId() == null ? null : new SensorId(entity.getSensorId()),
                entity.getDetectionSource(), entity.getCreatedAt(), toDomainSeverity(entity.getSeverity()),
                toDomainStatus(entity.getStatus()), entity.getTitle(), entity.getDescription(), entity.getAssignee(),
                entity.getUpdatedAt(), entity.getResolvedAt(),
                entity.getAnomalyIds().stream().map(AnomalyId::new).toList(),
                entity.getEventIds().stream().map(TelemetryEventId::new).toList(), comments, history);
    }

    IncidentEntity toEntity(Incident incident) {
        List<IncidentEntity.CommentValue> comments = incident.comments().stream()
                .map(value -> new IncidentEntity.CommentValue(value.id(), value.author(), value.message(), value.createdAt()))
                .toList();
        List<IncidentEntity.HistoryValue> history = incident.history().stream()
                .map(value -> new IncidentEntity.HistoryValue(value.id(), value.action(), value.actor(),
                        value.note(), value.occurredAt()))
                .toList();
        return new IncidentEntity(incident.id().value(), incident.correlationKey(), incident.deviceId().value(),
                incident.sensorId() == null ? null : incident.sensorId().value(), incident.detectionSource(),
                incident.createdAt(), toJpaSeverity(incident.severity()), toJpaStatus(incident.status()),
                incident.title(), incident.description(), incident.assignee(), incident.updatedAt(),
                incident.resolvedAt(), incident.anomalyIds().stream().map(AnomalyId::value).toList(),
                incident.eventIds().stream().map(TelemetryEventId::value).toList(), comments, history);
    }

    private IncidentSeverity toDomainSeverity(IncidentSeverityJpa value) {
        return switch (value) {
            case WARNING -> IncidentSeverity.WARNING;
            case CRITICAL -> IncidentSeverity.CRITICAL;
        };
    }
    private IncidentSeverityJpa toJpaSeverity(IncidentSeverity value) {
        return switch (value) {
            case WARNING -> IncidentSeverityJpa.WARNING;
            case CRITICAL -> IncidentSeverityJpa.CRITICAL;
        };
    }
    private IncidentStatus toDomainStatus(IncidentStatusJpa value) {
        return switch (value) {
            case OPEN -> IncidentStatus.OPEN;
            case ACKNOWLEDGED -> IncidentStatus.ACKNOWLEDGED;
            case INVESTIGATING -> IncidentStatus.INVESTIGATING;
            case RESOLVED -> IncidentStatus.RESOLVED;
            case REOPENED -> IncidentStatus.REOPENED;
        };
    }
    private IncidentStatusJpa toJpaStatus(IncidentStatus value) {
        return switch (value) {
            case OPEN -> IncidentStatusJpa.OPEN;
            case ACKNOWLEDGED -> IncidentStatusJpa.ACKNOWLEDGED;
            case INVESTIGATING -> IncidentStatusJpa.INVESTIGATING;
            case RESOLVED -> IncidentStatusJpa.RESOLVED;
            case REOPENED -> IncidentStatusJpa.REOPENED;
        };
    }
}
