package com.sentinel.core.telemetry;

import com.sentinel.core.device.DeviceId;
import com.sentinel.core.exception.InvalidDomainStateException;
import com.sentinel.core.sensor.SensorId;
import com.sentinel.core.simulation.SimulationId;

import java.time.Instant;
import java.util.Objects;
import java.util.OptionalLong;

/**
 * A single sensor reading passing through Sentinel's telemetry pipeline.
 *
 * <p>Deliberately an immutable value-like entity (all fields final, no
 * mutator methods) — unlike {@code Device}/{@code Sensor}, a telemetry
 * event does not change after it is recorded; correcting a bad reading
 * means recording a new event, not editing an old one, which matters for
 * audit integrity ("what did the sensor actually report at this
 * timestamp" must never be rewritable).</p>
 *
 * <p>{@link #eventTimestamp} and {@link #receivedAt} are deliberately two
 * separate fields, per the product brief's Section 5.3 requirement to
 * "Separate event time from ingestion time." {@code eventTimestamp} is when
 * the reading was taken (set by the simulator or, eventually, the device
 * itself); {@code receivedAt} is when Sentinel's backend actually processed
 * it. These can differ — a delayed or out-of-order event has an
 * {@code eventTimestamp} earlier than events the pipeline already
 * processed, which is exactly the condition {@link #isOutOfOrder} exists to
 * detect.</p>
 */
public final class TelemetryEvent {

    private final TelemetryEventId id;
    private final DeviceId deviceId;
    private final SensorId sensorId;
    private final double value;
    private final String unit;
    private final Instant eventTimestamp;
    private final Instant receivedAt;
    private final Long sequenceNumber;
    private final TelemetrySource source;
    private final SimulationId simulationId;

    private TelemetryEvent(TelemetryEventId id, DeviceId deviceId, SensorId sensorId, double value, String unit,
                            Instant eventTimestamp, Instant receivedAt, Long sequenceNumber, TelemetrySource source,
                            SimulationId simulationId) {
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

    /**
     * Records a newly received telemetry event. {@code receivedAt} is
     * always "now" at the moment of recording — it is never supplied by the
     * caller, because ingestion time is, by definition, when Sentinel saw
     * the event, not something a simulator or device can claim on its own
     * behalf (that would defeat the purpose of having both timestamps).
     */
    public static TelemetryEvent record(DeviceId deviceId, SensorId sensorId, double value, String unit,
                                         Instant eventTimestamp, Long sequenceNumber, TelemetrySource source) {
        return record(deviceId, sensorId, value, unit, eventTimestamp, sequenceNumber, source, null);
    }

    public static TelemetryEvent record(DeviceId deviceId, SensorId sensorId, double value, String unit,
                                         Instant eventTimestamp, Long sequenceNumber, TelemetrySource source,
                                         SimulationId simulationId) {
        TelemetryEvent event = new TelemetryEvent(TelemetryEventId.generate(), deviceId, sensorId, value, unit,
                eventTimestamp, Instant.now(), sequenceNumber, source, simulationId);
        event.validate();
        return event;
    }

    /** Reconstructs a {@code TelemetryEvent} from persisted state. */
    public static TelemetryEvent reconstruct(TelemetryEventId id, DeviceId deviceId, SensorId sensorId, double value,
                                              String unit, Instant eventTimestamp, Instant receivedAt,
                                              Long sequenceNumber, TelemetrySource source) {
        return reconstruct(id, deviceId, sensorId, value, unit, eventTimestamp, receivedAt, sequenceNumber, source, null);
    }

    public static TelemetryEvent reconstruct(TelemetryEventId id, DeviceId deviceId, SensorId sensorId, double value,
                                              String unit, Instant eventTimestamp, Instant receivedAt,
                                              Long sequenceNumber, TelemetrySource source, SimulationId simulationId) {
        TelemetryEvent event = new TelemetryEvent(id, deviceId, sensorId, value, unit, eventTimestamp, receivedAt,
                sequenceNumber, source, simulationId);
        event.validate();
        return event;
    }

    private void validate() {
        Objects.requireNonNull(deviceId, "deviceId must not be null");
        Objects.requireNonNull(sensorId, "sensorId must not be null");
        Objects.requireNonNull(eventTimestamp, "eventTimestamp must not be null");
        Objects.requireNonNull(receivedAt, "receivedAt must not be null");
        Objects.requireNonNull(source, "source must not be null");
        if (simulationId != null && source != TelemetrySource.SIMULATOR) {
            throw new InvalidDomainStateException("Only simulator telemetry can belong to a simulation");
        }
        if (Double.isNaN(value) || Double.isInfinite(value)) {
            throw new InvalidDomainStateException("Telemetry event value must be a finite number, got: " + value);
        }
        if (eventTimestamp.isAfter(receivedAt.plusSeconds(60))) {
            // A small forward-clock-skew allowance (60s) covers minor clock drift between the
            // simulator/device and the backend; anything beyond that means the event claims to be
            // from the future relative to when Sentinel actually received it, which is nonsensical
            // for a reading (as opposed to a scheduled/future event, which telemetry is not).
            throw new InvalidDomainStateException(
                    "Telemetry event timestamp (" + eventTimestamp + ") is implausibly after receivedAt (" + receivedAt + ")");
        }
    }

    /**
     * Whether this event's {@link #eventTimestamp} is older than the given
     * reference time by more than the given tolerance — i.e. it arrived
     * late relative to events the pipeline has already processed for this
     * sensor. The processing pipeline (Phase 3 Batch 3) uses this to flag
     * delayed/out-of-order events without rejecting them outright, per the
     * product brief's Section 5.3 requirement to "Handle... Out-of-order
     * events... Delayed events" rather than silently drop them.
     */
    public boolean isOutOfOrder(Instant referenceTime, java.time.Duration tolerance) {
        return eventTimestamp.isBefore(referenceTime.minus(tolerance));
    }

    public TelemetryEventId id() {
        return id;
    }

    public DeviceId deviceId() {
        return deviceId;
    }

    public SensorId sensorId() {
        return sensorId;
    }

    public double value() {
        return value;
    }

    public String unit() {
        return unit;
    }

    public Instant eventTimestamp() {
        return eventTimestamp;
    }

    public Instant receivedAt() {
        return receivedAt;
    }

    public OptionalLong sequenceNumber() {
        return sequenceNumber == null ? OptionalLong.empty() : OptionalLong.of(sequenceNumber);
    }

    public TelemetrySource source() {
        return source;
    }

    public java.util.Optional<SimulationId> simulationId() {
        return java.util.Optional.ofNullable(simulationId);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof TelemetryEvent that)) return false;
        return id.equals(that.id);
    }

    @Override
    public int hashCode() {
        return id.hashCode();
    }

    @Override
    public String toString() {
        return "TelemetryEvent{id=" + id + ", deviceId=" + deviceId + ", sensorId=" + sensorId
                + ", value=" + value + ", eventTimestamp=" + eventTimestamp + ", source=" + source + "}";
    }
}
