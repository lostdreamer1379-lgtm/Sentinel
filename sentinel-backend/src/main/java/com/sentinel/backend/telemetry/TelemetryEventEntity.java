package com.sentinel.backend.telemetry;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

/**
 * JPA persistence model for a {@code TelemetryEvent}. See
 * {@code DeviceEntity}'s Javadoc (sentinel-backend's device package) for
 * why this is a separate class from the domain
 * {@code com.sentinel.core.telemetry.TelemetryEvent} rather than an
 * annotated version of it.
 *
 * <p>Indexed on {@code (sensor_id, event_timestamp)} because the
 * processing pipeline's duplicate-detection and out-of-order checks
 * (via {@code findLatestForSensor}) query by sensor and order by
 * timestamp on every single tick — this is the hottest query path in the
 * whole telemetry subsystem, and an unindexed lookup here would make
 * every simulation tick progressively slower as the table grows.</p>
 */
@Entity
@Table(
        name = "telemetry_events",
        indexes = {
                @Index(name = "idx_telemetry_sensor_timestamp", columnList = "sensor_id,event_timestamp"),
                @Index(name = "idx_telemetry_device_timestamp", columnList = "device_id,event_timestamp")
        }
)
public class TelemetryEventEntity {

    @Id
    private UUID id;

    @Column(name = "device_id", nullable = false)
    private UUID deviceId;

    @Column(name = "sensor_id", nullable = false)
    private UUID sensorId;

    @Column(nullable = false)
    private double value;

    private String unit;

    @Column(name = "event_timestamp", nullable = false)
    private Instant eventTimestamp;

    @Column(name = "received_at", nullable = false)
    private Instant receivedAt;

    @Column(name = "sequence_number")
    private Long sequenceNumber;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private TelemetrySourceJpa source;

    @Column(name = "simulation_id")
    private UUID simulationId;

    protected TelemetryEventEntity() {
    }

    public TelemetryEventEntity(UUID id, UUID deviceId, UUID sensorId, double value, String unit,
                                 Instant eventTimestamp, Instant receivedAt, Long sequenceNumber,
                                 TelemetrySourceJpa source, UUID simulationId) {
        this.id = id;
        this.deviceId = deviceId;
        this.sensorId = sensorId;
        this.value = value;
        this.unit = unit;
        this.eventTimestamp = eventTimestamp;
        this.receivedAt = receivedAt;
        this.sequenceNumber = sequenceNumber;
        this.source = source;
        this.simulationId = simulationId;
    }

    public UUID getId() {
        return id;
    }

    public UUID getDeviceId() {
        return deviceId;
    }

    public UUID getSensorId() {
        return sensorId;
    }

    public double getValue() {
        return value;
    }

    public String getUnit() {
        return unit;
    }

    public Instant getEventTimestamp() {
        return eventTimestamp;
    }

    public Instant getReceivedAt() {
        return receivedAt;
    }

    public Long getSequenceNumber() {
        return sequenceNumber;
    }

    public TelemetrySourceJpa getSource() {
        return source;
    }

    public UUID getSimulationId() {
        return simulationId;
    }
}
