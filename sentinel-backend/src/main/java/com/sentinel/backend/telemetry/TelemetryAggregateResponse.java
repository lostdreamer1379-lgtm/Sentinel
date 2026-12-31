package com.sentinel.backend.telemetry;

import com.sentinel.core.telemetry.TelemetryAggregate;

import java.time.Instant;

/** API response shape for aggregated telemetry statistics over a time window. */
public record TelemetryAggregateResponse(
        String sensorId,
        Instant windowStart,
        Instant windowEnd,
        long count,
        double minValue,
        double maxValue,
        double averageValue
) {
    static TelemetryAggregateResponse from(TelemetryAggregate aggregate) {
        return new TelemetryAggregateResponse(
                aggregate.sensorId().toString(),
                aggregate.windowStart(),
                aggregate.windowEnd(),
                aggregate.count(),
                aggregate.minValue(),
                aggregate.maxValue(),
                aggregate.averageValue());
    }
}
