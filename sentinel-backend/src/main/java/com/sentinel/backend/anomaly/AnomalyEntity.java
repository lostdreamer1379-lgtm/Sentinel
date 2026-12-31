package com.sentinel.backend.anomaly;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OrderColumn;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "anomalies")
public class AnomalyEntity {

    @Id
    private UUID id;

    @Column(name = "correlation_key", nullable = false, length = 300)
    private String correlationKey;

    @Column(name = "device_id", nullable = false)
    private UUID deviceId;

    @Column(name = "sensor_id")
    private UUID sensorId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 40)
    private AnomalyRuleJpa rule;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private AnomalySeverityJpa severity;

    @Column(name = "observed_value")
    private Double observedValue;

    @Column(name = "expected_range", columnDefinition = "text")
    private String expectedRange;

    @Column(name = "first_detected_at", nullable = false)
    private Instant firstDetectedAt;

    @Column(name = "last_detected_at", nullable = false)
    private Instant lastDetectedAt;

    @Column(nullable = false, columnDefinition = "text")
    private String explanation;

    @Column(name = "occurrence_count", nullable = false)
    private long occurrenceCount;

    @Column(nullable = false)
    private boolean active;

    @Column(name = "resolved_at")
    private Instant resolvedAt;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "anomaly_event_refs", joinColumns = @JoinColumn(name = "anomaly_id"))
    @OrderColumn(name = "event_order")
    @Column(name = "telemetry_event_id", nullable = false)
    private List<UUID> eventIds = new ArrayList<>();

    protected AnomalyEntity() {
    }

    public AnomalyEntity(UUID id, String correlationKey, UUID deviceId, UUID sensorId,
                         AnomalyRuleJpa rule, AnomalySeverityJpa severity, Double observedValue,
                         String expectedRange, Instant firstDetectedAt, Instant lastDetectedAt,
                         String explanation, long occurrenceCount, boolean active, Instant resolvedAt,
                         List<UUID> eventIds) {
        this.id = id;
        this.correlationKey = correlationKey;
        this.deviceId = deviceId;
        this.sensorId = sensorId;
        this.rule = rule;
        this.severity = severity;
        this.observedValue = observedValue;
        this.expectedRange = expectedRange;
        this.firstDetectedAt = firstDetectedAt;
        this.lastDetectedAt = lastDetectedAt;
        this.explanation = explanation;
        this.occurrenceCount = occurrenceCount;
        this.active = active;
        this.resolvedAt = resolvedAt;
        this.eventIds = new ArrayList<>(eventIds);
    }

    public UUID getId() { return id; }
    public String getCorrelationKey() { return correlationKey; }
    public UUID getDeviceId() { return deviceId; }
    public UUID getSensorId() { return sensorId; }
    public AnomalyRuleJpa getRule() { return rule; }
    public AnomalySeverityJpa getSeverity() { return severity; }
    public Double getObservedValue() { return observedValue; }
    public String getExpectedRange() { return expectedRange; }
    public Instant getFirstDetectedAt() { return firstDetectedAt; }
    public Instant getLastDetectedAt() { return lastDetectedAt; }
    public String getExplanation() { return explanation; }
    public long getOccurrenceCount() { return occurrenceCount; }
    public boolean isActive() { return active; }
    public Instant getResolvedAt() { return resolvedAt; }
    public List<UUID> getEventIds() { return List.copyOf(eventIds); }
}
