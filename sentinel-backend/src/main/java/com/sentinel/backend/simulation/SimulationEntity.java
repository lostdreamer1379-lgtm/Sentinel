package com.sentinel.backend.simulation;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

/**
 * JPA persistence model for a {@code Simulation}. See device package's
 * {@code DeviceEntity} Javadoc for why this is distinct from the domain
 * {@code com.sentinel.core.simulation.Simulation}.
 */
@Entity
@Table(name = "simulations")
public class SimulationEntity {

    @Id
    private UUID id;

    @Column(name = "device_id", nullable = false)
    private UUID deviceId;

    @Enumerated(EnumType.STRING)
    @Column(name = "scenario_type", nullable = false)
    private ScenarioTypeJpa scenarioType;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private SimulationStatusJpa status;

    @Column(name = "interval_millis", nullable = false)
    private long intervalMillis;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "started_at")
    private Instant startedAt;

    @Column(name = "stopped_at")
    private Instant stoppedAt;

    @Column(name = "generated_count", nullable = false)
    private long generatedCount;

    @Column(name = "processed_count", nullable = false)
    private long processedCount;

    @Column(name = "failed_count", nullable = false)
    private long failedCount;

    @Column(name = "random_seed")
    private Long randomSeed;

    protected SimulationEntity() {
    }

    public SimulationEntity(UUID id, UUID deviceId, ScenarioTypeJpa scenarioType, SimulationStatusJpa status,
                             long intervalMillis, Instant createdAt, Instant startedAt, Instant stoppedAt,
                             long generatedCount, long processedCount, long failedCount, Long randomSeed) {
        this.id = id;
        this.deviceId = deviceId;
        this.scenarioType = scenarioType;
        this.status = status;
        this.intervalMillis = intervalMillis;
        this.createdAt = createdAt;
        this.startedAt = startedAt;
        this.stoppedAt = stoppedAt;
        this.generatedCount = generatedCount;
        this.processedCount = processedCount;
        this.failedCount = failedCount;
        this.randomSeed = randomSeed;
    }

    public UUID getId() {
        return id;
    }

    public UUID getDeviceId() {
        return deviceId;
    }

    public ScenarioTypeJpa getScenarioType() {
        return scenarioType;
    }

    public SimulationStatusJpa getStatus() {
        return status;
    }

    public long getIntervalMillis() {
        return intervalMillis;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getStartedAt() {
        return startedAt;
    }

    public Instant getStoppedAt() {
        return stoppedAt;
    }

    public long getGeneratedCount() {
        return generatedCount;
    }

    public long getProcessedCount() {
        return processedCount;
    }

    public long getFailedCount() {
        return failedCount;
    }

    public Long getRandomSeed() {
        return randomSeed;
    }
}
