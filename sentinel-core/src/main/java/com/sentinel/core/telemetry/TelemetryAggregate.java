package com.sentinel.core.telemetry;

import com.sentinel.core.sensor.SensorId;

import java.time.Instant;

/**
 * Aggregated statistics (min/max/avg/count) for one sensor over a time
 * window — the "Aggregations" part of the product brief's Section 5.3
 * telemetry query requirements, deferred from Phase 3 to Phase 4 because
 * device health (this phase) and the dashboard's charts are the first
 * actual consumers of aggregated-rather-than-raw telemetry.
 *
 * <p>{@code count == 0} represents "no telemetry in this window" — in that
 * case {@code minValue}/{@code maxValue}/{@code averageValue} are all
 * {@code 0.0} by convention (not {@code null} or {@code NaN}), since this
 * is a record returned over the REST API as plain JSON numbers; callers
 * must check {@code count} before trusting the other fields, exactly as
 * they would need to check for an empty list before computing a min/max
 * themselves.</p>
 */
public record TelemetryAggregate(
        SensorId sensorId,
        Instant windowStart,
        Instant windowEnd,
        long count,
        double minValue,
        double maxValue,
        double averageValue
) {
    public static TelemetryAggregate empty(SensorId sensorId, Instant windowStart, Instant windowEnd) {
        return new TelemetryAggregate(sensorId, windowStart, windowEnd, 0, 0.0, 0.0, 0.0);
    }
}
