package com.sentinel.core.telemetry;

/**
 * Outcome of submitting one reading to
 * {@link TelemetryProcessingService#process}.
 *
 * <p>A sealed interface rather than an exception-per-outcome or a single
 * boolean: per the product brief's Section 5.3 requirement to handle
 * invalid, duplicate, out-of-order, delayed, and unknown-device/sensor
 * events, several of these are expected, non-exceptional outcomes (a
 * duplicate event is not a bug — it is normal network behavior — so it
 * should not unwind the call stack as an exception). Callers (the
 * simulator's event generator, and eventually real device ingestion)
 * pattern-match on the result to decide what counts toward "processed"
 * vs. "failed" statistics.</p>
 */
public sealed interface TelemetryProcessingResult {

    /** The event passed validation and was persisted. */
    record Accepted(TelemetryEvent event) implements TelemetryProcessingResult {}

    /** The event is an exact duplicate of one already recorded; not re-persisted. */
    record Duplicate(TelemetryEvent candidate) implements TelemetryProcessingResult {}

    /**
     * The event was accepted and persisted, but its event timestamp is
     * older than the sensor's most recently processed event by more than
     * the pipeline's out-of-order tolerance. Still stored — out-of-order
     * does not mean invalid — but flagged so callers/metrics can
     * distinguish it from a normal in-order reading.
     */
    record AcceptedOutOfOrder(TelemetryEvent event) implements TelemetryProcessingResult {}

    /** The referenced device does not exist, is archived, or is disabled. */
    record UnknownDevice(String deviceId) implements TelemetryProcessingResult {}

    /** The referenced sensor does not exist on the given device, or is disabled. */
    record UnknownSensor(String deviceId, String sensorId) implements TelemetryProcessingResult {}

    /** The reading itself failed validation (NaN/infinite value, implausible timestamp). */
    record Rejected(String reason) implements TelemetryProcessingResult {}
}
