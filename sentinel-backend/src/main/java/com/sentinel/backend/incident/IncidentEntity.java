package com.sentinel.backend.incident;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Embeddable;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OrderColumn;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "incidents", uniqueConstraints = @UniqueConstraint(name = "uq_incidents_correlation_key", columnNames = "correlation_key"))
public class IncidentEntity {

    @Id
    private UUID id;

    @Column(name = "correlation_key", nullable = false, length = 300)
    private String correlationKey;

    @Column(name = "device_id", nullable = false)
    private UUID deviceId;

    @Column(name = "sensor_id")
    private UUID sensorId;

    @Column(name = "detection_source", nullable = false, length = 40)
    private String detectionSource;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(nullable = false, length = 20)
    @Enumerated(EnumType.STRING)
    private IncidentSeverityJpa severity;

    @Column(nullable = false, length = 20)
    @Enumerated(EnumType.STRING)
    private IncidentStatusJpa status;

    @Column(nullable = false, length = 300)
    private String title;

    @Column(nullable = false, columnDefinition = "text")
    private String description;

    @Column(length = 200)
    private String assignee;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @Column(name = "resolved_at")
    private Instant resolvedAt;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "incident_anomalies", joinColumns = @JoinColumn(name = "incident_id"))
    @OrderColumn(name = "anomaly_order")
    @Column(name = "anomaly_id", nullable = false)
    private List<UUID> anomalyIds = new ArrayList<>();

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "incident_event_refs", joinColumns = @JoinColumn(name = "incident_id"))
    @OrderColumn(name = "event_order")
    @Column(name = "telemetry_event_id", nullable = false)
    private List<UUID> eventIds = new ArrayList<>();

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "incident_comments", joinColumns = @JoinColumn(name = "incident_id"))
    @OrderColumn(name = "comment_order")
    private List<CommentValue> comments = new ArrayList<>();

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "incident_history", joinColumns = @JoinColumn(name = "incident_id"))
    @OrderColumn(name = "history_order")
    private List<HistoryValue> history = new ArrayList<>();

    protected IncidentEntity() {
    }

    public IncidentEntity(UUID id, String correlationKey, UUID deviceId, UUID sensorId,
                          String detectionSource, Instant createdAt, IncidentSeverityJpa severity,
                          IncidentStatusJpa status, String title, String description, String assignee,
                          Instant updatedAt, Instant resolvedAt, List<UUID> anomalyIds, List<UUID> eventIds,
                          List<CommentValue> comments, List<HistoryValue> history) {
        this.id = id;
        this.correlationKey = correlationKey;
        this.deviceId = deviceId;
        this.sensorId = sensorId;
        this.detectionSource = detectionSource;
        this.createdAt = createdAt;
        this.severity = severity;
        this.status = status;
        this.title = title;
        this.description = description;
        this.assignee = assignee;
        this.updatedAt = updatedAt;
        this.resolvedAt = resolvedAt;
        this.anomalyIds = new ArrayList<>(anomalyIds);
        this.eventIds = new ArrayList<>(eventIds);
        this.comments = new ArrayList<>(comments);
        this.history = new ArrayList<>(history);
    }

    public UUID getId() { return id; }
    public String getCorrelationKey() { return correlationKey; }
    public UUID getDeviceId() { return deviceId; }
    public UUID getSensorId() { return sensorId; }
    public String getDetectionSource() { return detectionSource; }
    public Instant getCreatedAt() { return createdAt; }
    public IncidentSeverityJpa getSeverity() { return severity; }
    public IncidentStatusJpa getStatus() { return status; }
    public String getTitle() { return title; }
    public String getDescription() { return description; }
    public String getAssignee() { return assignee; }
    public Instant getUpdatedAt() { return updatedAt; }
    public Instant getResolvedAt() { return resolvedAt; }
    public List<UUID> getAnomalyIds() { return List.copyOf(anomalyIds); }
    public List<UUID> getEventIds() { return List.copyOf(eventIds); }
    public List<CommentValue> getComments() { return List.copyOf(comments); }
    public List<HistoryValue> getHistory() { return List.copyOf(history); }

    @Embeddable
    public static class CommentValue {
        @Column(name = "comment_id", nullable = false, length = 36)
        private String id;
        @Column(nullable = false, length = 200)
        private String author;
        @Column(nullable = false, columnDefinition = "text")
        private String message;
        @Column(name = "created_at", nullable = false)
        private Instant createdAt;

        protected CommentValue() { }
        public CommentValue(String id, String author, String message, Instant createdAt) {
            this.id = id; this.author = author; this.message = message; this.createdAt = createdAt;
        }
        public String getId() { return id; }
        public String getAuthor() { return author; }
        public String getMessage() { return message; }
        public Instant getCreatedAt() { return createdAt; }
    }

    @Embeddable
    public static class HistoryValue {
        @Column(name = "history_id", nullable = false, length = 36)
        private String id;
        @Column(nullable = false, length = 40)
        private String action;
        @Column(nullable = false, length = 200)
        private String actor;
        @Column(columnDefinition = "text")
        private String note;
        @Column(name = "occurred_at", nullable = false)
        private Instant occurredAt;

        protected HistoryValue() { }
        public HistoryValue(String id, String action, String actor, String note, Instant occurredAt) {
            this.id = id; this.action = action; this.actor = actor; this.note = note; this.occurredAt = occurredAt;
        }
        public String getId() { return id; }
        public String getAction() { return action; }
        public String getActor() { return actor; }
        public String getNote() { return note; }
        public Instant getOccurredAt() { return occurredAt; }
    }
}
