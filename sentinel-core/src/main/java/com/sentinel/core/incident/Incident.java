package com.sentinel.core.incident;

import com.sentinel.core.anomaly.Anomaly;
import com.sentinel.core.anomaly.AnomalyId;
import com.sentinel.core.anomaly.AnomalySeverity;
import com.sentinel.core.device.DeviceId;
import com.sentinel.core.exception.IllegalStateTransitionException;
import com.sentinel.core.exception.InvalidDomainStateException;
import com.sentinel.core.sensor.SensorId;
import com.sentinel.core.telemetry.TelemetryEventId;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

/**
 * Operator-facing aggregate that correlates repeated anomalies for the same
 * device, sensor and rule into one lifecycle and audit timeline.
 */
public final class Incident {

    private final IncidentId id;
    private final String correlationKey;
    private final DeviceId deviceId;
    private final SensorId sensorId;
    private final String detectionSource;
    private final Instant createdAt;
    private IncidentSeverity severity;
    private IncidentStatus status;
    private String title;
    private String description;
    private String assignee;
    private Instant updatedAt;
    private Instant resolvedAt;
    private final List<AnomalyId> anomalyIds;
    private final List<TelemetryEventId> eventIds;
    private final List<Comment> comments;
    private final List<HistoryEntry> history;

    private Incident(IncidentId id, String correlationKey, DeviceId deviceId, SensorId sensorId,
                     String detectionSource, Instant createdAt, IncidentSeverity severity,
                     IncidentStatus status, String title, String description, String assignee,
                     Instant updatedAt, Instant resolvedAt, List<AnomalyId> anomalyIds,
                     List<TelemetryEventId> eventIds, List<Comment> comments, List<HistoryEntry> history) {
        this.id = Objects.requireNonNull(id, "id must not be null");
        if (correlationKey == null || correlationKey.isBlank()) {
            throw new InvalidDomainStateException("Incident correlation key must not be blank");
        }
        this.correlationKey = correlationKey;
        this.deviceId = Objects.requireNonNull(deviceId, "deviceId must not be null");
        this.sensorId = sensorId;
        this.detectionSource = Objects.requireNonNull(detectionSource, "detectionSource must not be null");
        this.createdAt = Objects.requireNonNull(createdAt, "createdAt must not be null");
        this.severity = Objects.requireNonNull(severity, "severity must not be null");
        this.status = Objects.requireNonNull(status, "status must not be null");
        this.title = requireText(title, "title");
        this.description = requireText(description, "description");
        this.assignee = assignee;
        this.updatedAt = Objects.requireNonNull(updatedAt, "updatedAt must not be null");
        this.resolvedAt = resolvedAt;
        this.anomalyIds = new ArrayList<>(anomalyIds == null ? List.of() : anomalyIds);
        this.eventIds = new ArrayList<>(eventIds == null ? List.of() : eventIds);
        this.comments = new ArrayList<>(comments == null ? List.of() : comments);
        this.history = new ArrayList<>(history == null ? List.of() : history);
        if (status == IncidentStatus.RESOLVED && resolvedAt == null) {
            throw new InvalidDomainStateException("Resolved incidents must have a resolvedAt timestamp");
        }
        if (status != IncidentStatus.RESOLVED && resolvedAt != null) {
            throw new InvalidDomainStateException("Active incidents must not have a resolvedAt timestamp");
        }
    }

    public static Incident open(Anomaly anomaly, String title, Instant now) {
        Incident incident = new Incident(IncidentId.generate(), anomaly.correlationKey(), anomaly.deviceId(),
                anomaly.sensorId(), anomaly.rule().name(), now,
                toIncidentSeverity(anomaly.severity()), IncidentStatus.OPEN, title, anomaly.explanation(),
                null, now, null, List.of(anomaly.id()), anomaly.eventIds(), List.of(), List.of());
        incident.addHistory("CREATED", "system", anomaly.explanation(), now);
        return incident;
    }

    public static Incident reconstruct(IncidentId id, String correlationKey, DeviceId deviceId,
                                       SensorId sensorId, String detectionSource, Instant createdAt,
                                       IncidentSeverity severity, IncidentStatus status, String title,
                                       String description, String assignee, Instant updatedAt,
                                       Instant resolvedAt, List<AnomalyId> anomalyIds,
                                       List<TelemetryEventId> eventIds, List<Comment> comments,
                                       List<HistoryEntry> history) {
        return new Incident(id, correlationKey, deviceId, sensorId, detectionSource, createdAt,
                severity, status, title, description, assignee, updatedAt, resolvedAt,
                anomalyIds, eventIds, comments, history);
    }

    public void recordAnomaly(Anomaly anomaly, Instant now) {
        if (!correlationKey.equals(anomaly.correlationKey())) {
            throw new InvalidDomainStateException("Anomaly correlation key does not match this incident");
        }
        if (status == IncidentStatus.RESOLVED) {
            status = IncidentStatus.REOPENED;
            resolvedAt = null;
            addHistory("REOPENED", "system", "A new matching anomaly was detected", now);
        }
        if (anomaly.severity() == AnomalySeverity.CRITICAL) {
            severity = IncidentSeverity.CRITICAL;
        }
        addUnique(anomalyIds, anomaly.id());
        anomaly.eventIds().forEach(eventId -> addUnique(eventIds, eventId));
        description = anomaly.explanation();
        updatedAt = now;
    }

    public void acknowledge(String actor, Instant now) {
        requireStatus(IncidentStatus.OPEN, IncidentStatus.REOPENED, IncidentStatus.ACKNOWLEDGED);
        status = IncidentStatus.ACKNOWLEDGED;
        updatedAt = now;
        addHistory("ACKNOWLEDGED", actor, null, now);
    }

    public void investigate(String actor, Instant now) {
        requireStatus(IncidentStatus.OPEN, IncidentStatus.ACKNOWLEDGED,
                IncidentStatus.REOPENED, IncidentStatus.INVESTIGATING);
        status = IncidentStatus.INVESTIGATING;
        updatedAt = now;
        addHistory("INVESTIGATING", actor, null, now);
    }

    public void assign(String actor, String newAssignee, Instant now) {
        assignee = requireText(newAssignee, "assignee");
        updatedAt = now;
        addHistory("ASSIGNED", actor, "Assigned to " + assignee, now);
    }

    public void addComment(String author, String message, Instant now) {
        String checkedAuthor = requireText(author, "author");
        String checkedMessage = requireText(message, "comment");
        comments.add(new Comment(UUID.randomUUID().toString(), checkedAuthor, checkedMessage, now));
        updatedAt = now;
        addHistory("COMMENTED", checkedAuthor, checkedMessage, now);
    }

    public void resolve(String actor, String note, Instant now) {
        if (status == IncidentStatus.RESOLVED) {
            throw new IllegalStateTransitionException("Incident", status, IncidentStatus.RESOLVED);
        }
        status = IncidentStatus.RESOLVED;
        resolvedAt = now;
        updatedAt = now;
        addHistory("RESOLVED", actor, note, now);
    }

    public void reopen(String actor, String note, Instant now) {
        requireStatus(IncidentStatus.RESOLVED);
        status = IncidentStatus.REOPENED;
        resolvedAt = null;
        updatedAt = now;
        addHistory("REOPENED", actor, note, now);
    }

    private void requireStatus(IncidentStatus... allowed) {
        for (IncidentStatus candidate : allowed) {
            if (status == candidate) {
                return;
            }
        }
        throw new IllegalStateTransitionException("Incident", status, allowed[0]);
    }

    private void addHistory(String action, String actor, String note, Instant at) {
        history.add(new HistoryEntry(UUID.randomUUID().toString(), action,
                requireText(actor, "actor"), note, at));
    }

    private static <T> void addUnique(List<T> values, T value) {
        if (!values.contains(value)) {
            values.add(value);
        }
    }

    private static String requireText(String value, String field) {
        if (value == null || value.isBlank()) {
            throw new InvalidDomainStateException("Incident " + field + " must not be blank");
        }
        return value.trim();
    }

    private static IncidentSeverity toIncidentSeverity(AnomalySeverity severity) {
        return switch (severity) {
            case WARNING -> IncidentSeverity.WARNING;
            case CRITICAL -> IncidentSeverity.CRITICAL;
        };
    }

    public IncidentId id() { return id; }
    public String correlationKey() { return correlationKey; }
    public DeviceId deviceId() { return deviceId; }
    public SensorId sensorId() { return sensorId; }
    public String detectionSource() { return detectionSource; }
    public Instant createdAt() { return createdAt; }
    public IncidentSeverity severity() { return severity; }
    public IncidentStatus status() { return status; }
    public String title() { return title; }
    public String description() { return description; }
    public String assignee() { return assignee; }
    public Instant updatedAt() { return updatedAt; }
    public Instant resolvedAt() { return resolvedAt; }
    public List<AnomalyId> anomalyIds() { return List.copyOf(anomalyIds); }
    public List<TelemetryEventId> eventIds() { return List.copyOf(eventIds); }
    public List<Comment> comments() { return List.copyOf(comments); }
    public List<HistoryEntry> history() { return List.copyOf(history); }

    public record Comment(String id, String author, String message, Instant createdAt) {
        public Comment {
            Objects.requireNonNull(id, "id must not be null");
            Objects.requireNonNull(author, "author must not be null");
            Objects.requireNonNull(message, "message must not be null");
            Objects.requireNonNull(createdAt, "createdAt must not be null");
        }
    }

    public record HistoryEntry(String id, String action, String actor, String note, Instant occurredAt) {
        public HistoryEntry {
            Objects.requireNonNull(id, "id must not be null");
            Objects.requireNonNull(action, "action must not be null");
            Objects.requireNonNull(actor, "actor must not be null");
            Objects.requireNonNull(occurredAt, "occurredAt must not be null");
        }
    }
}
