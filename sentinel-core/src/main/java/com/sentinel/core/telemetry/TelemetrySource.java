package com.sentinel.core.telemetry;

/**
 * Where a {@link TelemetryEvent} originated.
 *
 * <p>This enum exists specifically to satisfy the product brief's mandatory
 * rule (Section 5.2): "Simulated telemetry must pass through the same
 * validation and processing pipeline as any future real device telemetry."
 * {@code SIMULATOR}-sourced and {@code DEVICE}-sourced events are processed
 * by the identical {@code TelemetryProcessingService} pipeline — this field
 * is retained purely as provenance metadata for display and debugging
 * ("was this reading real or simulated?"), never as a branch point in the
 * processing logic itself. If processing logic ever needs to special-case
 * one source over the other, that is a signal the pipeline has stopped
 * being "shared" and should be treated as a bug, not a feature.</p>
 */
public enum TelemetrySource {
    SIMULATOR,
    DEVICE
}
