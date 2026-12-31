package com.sentinel.core.telemetry;

import com.sentinel.core.sensor.SensorId;

import java.time.Instant;
import java.util.Optional;

/**
 * Persistence port for {@link TelemetryEvent}s. Implemented by a JPA
 * adapter in sentinel-backend (Phase 3 Batch 4), exactly as
 * {@code DeviceRepository} is — see that interface's Javadoc for the
 * dependency-inversion rationale, which applies identically here.
 */
public interface TelemetryRepository {

    TelemetryEvent save(TelemetryEvent event);

    TelemetryPage query(TelemetryQuery query);

    /**
     * The most recent event recorded for a given sensor, if any. Used by
     * the processing pipeline's out-of-order/duplicate detection, and by
     * device health calculation in Phase 4 ("recent telemetry").
     */
    Optional<TelemetryEvent> findLatestForSensor(SensorId sensorId);

    /**
     * Idempotency check: has an event with this exact device, sensor,
     * event timestamp and sequence number already been recorded? Used by
     * the processing pipeline's duplicate detection (product brief Section
     * 5.3: "Detect duplicates... Use appropriate idempotency mechanisms").
     */
    boolean existsDuplicate(TelemetryEvent candidate);

    /**
     * Aggregated min/max/avg/count for one sensor's readings within
     * {@code [windowStart, windowEnd]}. Returns {@link TelemetryAggregate#empty}
     * when the sensor has no telemetry in that window, never an empty
     * {@link Optional} or an exception — "no data in this window" is a
     * normal, expected outcome for a quiet sensor or a device that was
     * just registered, not an error condition.
     */
    TelemetryAggregate aggregate(SensorId sensorId, Instant windowStart, Instant windowEnd);
}
