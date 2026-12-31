package com.sentinel.core.simulation;

import com.sentinel.core.device.DeviceId;
import com.sentinel.core.exception.IllegalStateTransitionException;
import com.sentinel.core.exception.InvalidDomainStateException;

import java.time.Duration;
import java.time.Instant;
import java.util.Objects;
import java.util.Optional;

/**
 * A virtual device simulation run: tracks which device/scenario/interval it
 * is configured with, its explicit lifecycle state, and running counters.
 *
 * <p>This class owns the state machine transition rules (product brief
 * Section 5.2: "Validate transitions. Prevent duplicate scheduled tasks.
 * Cancel scheduled tasks when stopping.") but, notably, does <em>not</em>
 * own the actual scheduling — no {@code ScheduledExecutorService}, no
 * thread, no I/O. That lives in {@code SimulationRunner}
 * (sentinel-backend, Phase 3 Batch 3), which holds one {@code Simulation}
 * per running scheduled task and consults its state before each tick. This
 * mirrors the {@code Device}/{@code DeviceManagementService} split: the
 * aggregate enforces its own invariants; infrastructure concerns (threads,
 * schedules) live one layer up, in the module allowed to depend on them.</p>
 *
 * <p>Counters ({@link #generatedCount}, {@link #processedCount},
 * {@link #failedCount}) are incremented by the runner as it works through
 * {@code TelemetryProcessingResult} outcomes — generated counts every tick
 * that produced a candidate value (including ones the pipeline later
 * rejects), processed counts {@code Accepted}/{@code AcceptedOutOfOrder},
 * and failed counts {@code Rejected}/{@code UnknownDevice}/{@code
 * UnknownSensor}. {@code Duplicate} increments neither — a duplicate is
 * neither new progress nor a failure, it is the pipeline correctly
 * recognizing it already has this data.</p>
 */
public final class Simulation {

    private final SimulationId id;
    private final DeviceId deviceId;
    private ScenarioType scenarioType;
    private SimulationStatus status;
    private Duration interval;
    private final Instant createdAt;
    private Instant startedAt;
    private Instant stoppedAt;
    private long generatedCount;
    private long processedCount;
    private long failedCount;
    private final Long randomSeed;

    private Simulation(SimulationId id, DeviceId deviceId, ScenarioType scenarioType, SimulationStatus status,
                        Duration interval, Instant createdAt, Instant startedAt, Instant stoppedAt,
                        long generatedCount, long processedCount, long failedCount, Long randomSeed) {
        this.id = id;
        this.deviceId = deviceId;
        this.scenarioType = scenarioType;
        this.status = status;
        this.interval = interval;
        this.createdAt = createdAt;
        this.startedAt = startedAt;
        this.stoppedAt = stoppedAt;
        this.generatedCount = generatedCount;
        this.processedCount = processedCount;
        this.failedCount = failedCount;
        this.randomSeed = randomSeed;
    }

    /**
     * Creates a new simulation in {@link SimulationStatus#CREATED} state —
     * configured but not yet scheduled. {@code randomSeed} is optional; when
     * provided, the scenario's random generation becomes deterministic
     * (product brief Section 5.2: "Use deterministic random seeds when
     * reproducible testing is required"), which {@code SimulationRunner}
     * achieves by seeding a {@code java.util.Random} with it rather than
     * using {@code ThreadLocalRandom}.
     */
    public static Simulation create(DeviceId deviceId, ScenarioType scenarioType, Duration interval, Long randomSeed) {
        Simulation simulation = new Simulation(SimulationId.generate(), deviceId, scenarioType,
                SimulationStatus.CREATED, interval, Instant.now(), null, null, 0, 0, 0, randomSeed);
        simulation.validate();
        return simulation;
    }

    public static Simulation reconstruct(SimulationId id, DeviceId deviceId, ScenarioType scenarioType,
                                          SimulationStatus status, Duration interval, Instant createdAt,
                                          Instant startedAt, Instant stoppedAt, long generatedCount,
                                          long processedCount, long failedCount, Long randomSeed) {
        Simulation simulation = new Simulation(id, deviceId, scenarioType, status, interval, createdAt, startedAt,
                stoppedAt, generatedCount, processedCount, failedCount, randomSeed);
        simulation.validate();
        return simulation;
    }

    private void validate() {
        Objects.requireNonNull(deviceId, "deviceId must not be null");
        Objects.requireNonNull(scenarioType, "scenarioType must not be null");
        Objects.requireNonNull(status, "status must not be null");
        Objects.requireNonNull(interval, "interval must not be null");
        if (interval.isNegative() || interval.isZero()) {
            throw new InvalidDomainStateException("Simulation interval must be positive, got: " + interval);
        }
        if (interval.toMillis() < 100) {
            throw new InvalidDomainStateException(
                    "Simulation interval must be at least 100ms to avoid unbounded thread/task creation, got: " + interval);
        }
    }

    public void start() {
        requireTransition(SimulationStatus.CREATED, SimulationStatus.RUNNING);
        this.status = SimulationStatus.RUNNING;
        this.startedAt = Instant.now();
    }

    public void pause() {
        requireTransition(SimulationStatus.RUNNING, SimulationStatus.PAUSED);
        this.status = SimulationStatus.PAUSED;
    }

    public void resume() {
        requireTransition(SimulationStatus.PAUSED, SimulationStatus.RUNNING);
        this.status = SimulationStatus.RUNNING;
    }

    public void stop() {
        if (status != SimulationStatus.RUNNING && status != SimulationStatus.PAUSED) {
            throw new IllegalStateTransitionException("Simulation", status, SimulationStatus.STOPPED);
        }
        this.status = SimulationStatus.STOPPED;
        this.stoppedAt = Instant.now();
    }

    /**
     * Marks the simulation failed. Unlike every other transition, this one
     * is allowed from any non-terminal state — a failure (an unexpected
     * exception in the runner's tick loop, for instance) can legitimately
     * happen while CREATED, RUNNING, or PAUSED, and the product brief's
     * Section 5.2 requirement that "One simulation failure must not crash
     * the entire application" means the runner needs an escape hatch into
     * this terminal state from wherever the simulation currently is.
     */
    public void fail() {
        if (status.isTerminal()) {
            throw new IllegalStateTransitionException("Simulation", status, SimulationStatus.FAILED);
        }
        this.status = SimulationStatus.FAILED;
        this.stoppedAt = Instant.now();
    }

    public void changeScenario(ScenarioType newScenarioType) {
        Objects.requireNonNull(newScenarioType, "newScenarioType must not be null");
        this.scenarioType = newScenarioType;
    }

    public void changeInterval(Duration newInterval) {
        Duration previous = this.interval;
        this.interval = newInterval;
        try {
            validate();
        } catch (InvalidDomainStateException ex) {
            this.interval = previous;
            throw ex;
        }
    }

    public void recordTickOutcome(TickOutcome outcome) {
        this.generatedCount++;
        switch (outcome) {
            case PROCESSED -> this.processedCount++;
            case FAILED -> this.failedCount++;
            case DUPLICATE -> { /* counted as generated only, per the class Javadoc */ }
        }
    }

    private void requireTransition(SimulationStatus requiredCurrent, SimulationStatus target) {
        if (status != requiredCurrent) {
            throw new IllegalStateTransitionException("Simulation", status, target);
        }
    }

    public SimulationId id() {
        return id;
    }

    public DeviceId deviceId() {
        return deviceId;
    }

    public ScenarioType scenarioType() {
        return scenarioType;
    }

    public SimulationStatus status() {
        return status;
    }

    public Duration interval() {
        return interval;
    }

    public Instant createdAt() {
        return createdAt;
    }

    public Optional<Instant> startedAt() {
        return Optional.ofNullable(startedAt);
    }

    public Optional<Instant> stoppedAt() {
        return Optional.ofNullable(stoppedAt);
    }

    public long generatedCount() {
        return generatedCount;
    }

    public long processedCount() {
        return processedCount;
    }

    public long failedCount() {
        return failedCount;
    }

    public Optional<Long> randomSeed() {
        return Optional.ofNullable(randomSeed);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Simulation that)) return false;
        return id.equals(that.id);
    }

    @Override
    public int hashCode() {
        return id.hashCode();
    }

    @Override
    public String toString() {
        return "Simulation{id=" + id + ", deviceId=" + deviceId + ", scenarioType=" + scenarioType
                + ", status=" + status + ", generatedCount=" + generatedCount + "}";
    }

    /** Outcome of one simulated tick, for {@link #recordTickOutcome}. */
    public enum TickOutcome {
        PROCESSED, FAILED, DUPLICATE
    }
}
