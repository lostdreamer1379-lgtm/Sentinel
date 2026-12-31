package com.sentinel.core.telemetry;

import com.sentinel.core.device.Device;
import com.sentinel.core.device.DeviceId;
import com.sentinel.core.device.DeviceRepository;
import com.sentinel.core.exception.InvalidDomainStateException;
import com.sentinel.core.sensor.Sensor;
import com.sentinel.core.sensor.SensorId;
import com.sentinel.core.simulation.SimulationId;

import java.time.Duration;
import java.time.Instant;
import java.util.Objects;
import java.util.Optional;

/**
 * The shared telemetry processing pipeline. This class is the literal
 * implementation of the product brief's mandatory Section 5.2 rule:
 * "Simulated telemetry must pass through the same validation and
 * processing pipeline as any future real device telemetry. Never write
 * simulator readings directly into frontend state or bypass the backend
 * processing engine." Both the simulator (Phase 3 Batch 3) and any future
 * real-device ingestion endpoint call {@link #process} — there is no
 * separate "simulator fast path."
 *
 * <p>Processing stages (product brief Section 5.3), implemented in order:
 * <ol>
 *   <li>Verify device exists and is operationally active</li>
 *   <li>Verify sensor exists on that device and is enabled</li>
 *   <li>Validate the reading itself (delegated to {@link TelemetryEvent#record}, which rejects NaN/infinite values and implausible timestamps)</li>
 *   <li>Detect duplicates (idempotency check against {@link TelemetryRepository#existsDuplicate})</li>
 *   <li>Detect out-of-order/delayed events (compared against the sensor's latest recorded event)</li>
 *   <li>Persist</li>
 * </ol>
 * Anomaly evaluation and health updates (stages 11-12 in the brief's
 * numbered list) are deliberately *not* done here — they are Phase 4/5
 * concerns layered on top of this pipeline's output, not inside it, to keep
 * this class focused on one responsibility: is this reading valid,
 * non-duplicate telemetry, and should it be stored.</p>
 */
public final class TelemetryProcessingService {

    /** Events arriving in correct order relative to the latest stored event are never flagged. Anything older than this tolerance behind the latest event is considered out-of-order. */
    private static final Duration OUT_OF_ORDER_TOLERANCE = Duration.ofSeconds(5);

    private final DeviceRepository deviceRepository;
    private final TelemetryRepository telemetryRepository;
    private final TelemetryEventObserver eventObserver;

    public TelemetryProcessingService(DeviceRepository deviceRepository, TelemetryRepository telemetryRepository) {
        this(deviceRepository, telemetryRepository, TelemetryEventObserver.noop());
    }

    public TelemetryProcessingService(DeviceRepository deviceRepository, TelemetryRepository telemetryRepository,
                                      TelemetryEventObserver eventObserver) {
        this.deviceRepository = Objects.requireNonNull(deviceRepository, "deviceRepository must not be null");
        this.telemetryRepository = Objects.requireNonNull(telemetryRepository, "telemetryRepository must not be null");
        this.eventObserver = Objects.requireNonNull(eventObserver, "eventObserver must not be null");
    }

    public TelemetryProcessingResult process(DeviceId deviceId, SensorId sensorId, double value,
                                              Instant eventTimestamp, Long sequenceNumber, TelemetrySource source) {
        return process(deviceId, sensorId, value, eventTimestamp, sequenceNumber, source, null);
    }

    public TelemetryProcessingResult process(DeviceId deviceId, SensorId sensorId, double value,
                                              Instant eventTimestamp, Long sequenceNumber, TelemetrySource source,
                                              SimulationId simulationId) {
        Optional<Device> deviceOpt = deviceRepository.findById(deviceId);
        if (deviceOpt.isEmpty() || !deviceOpt.get().status().isOperationallyActive()) {
            return new TelemetryProcessingResult.UnknownDevice(deviceId.toString());
        }
        Device device = deviceOpt.get();

        Optional<Sensor> sensorOpt = device.findSensor(sensorId);
        if (sensorOpt.isEmpty() || !sensorOpt.get().enabled()) {
            return new TelemetryProcessingResult.UnknownSensor(deviceId.toString(), sensorId.toString());
        }
        Sensor sensor = sensorOpt.get();

        TelemetryEvent candidate;
        try {
            candidate = TelemetryEvent.record(deviceId, sensorId, value, sensor.unit(), eventTimestamp,
                    sequenceNumber, source, simulationId);
        } catch (InvalidDomainStateException ex) {
            return new TelemetryProcessingResult.Rejected(ex.getMessage());
        }

        if (telemetryRepository.existsDuplicate(candidate)) {
            return new TelemetryProcessingResult.Duplicate(candidate);
        }

        Optional<TelemetryEvent> previousEvent = telemetryRepository.findLatestForSensor(sensorId);
        boolean outOfOrder = previousEvent
                .map(latest -> candidate.eventTimestamp().isBefore(latest.eventTimestamp().minus(OUT_OF_ORDER_TOLERANCE)))
                .orElse(false);

        TelemetryEvent saved = telemetryRepository.save(candidate);
        device.recordHeartbeat(saved.receivedAt());
        deviceRepository.save(device);
        if (!outOfOrder) {
            eventObserver.onAccepted(device, sensor, saved, previousEvent);
        }

        return outOfOrder
                ? new TelemetryProcessingResult.AcceptedOutOfOrder(saved)
                : new TelemetryProcessingResult.Accepted(saved);
    }
}
