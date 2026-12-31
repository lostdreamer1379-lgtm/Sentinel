package com.sentinel.backend.telemetry;

import com.sentinel.core.telemetry.TelemetryEvent;
import com.sentinel.core.telemetry.TelemetrySource;

import java.time.Instant;

/** API response shape for one telemetry event. */
public record TelemetryEventResponse(
        String id,
        String deviceId,
        String sensorId,
        double value,
        String unit,
        Instant eventTimestamp,
        Instant receivedAt,
        Long sequenceNumber,
        TelemetrySource source
) {
    static TelemetryEventResponse from(TelemetryEvent event) {
        return new TelemetryEventResponse(
                event.id().toString(),
                event.deviceId().toString(),
                event.sensorId().toString(),
                event.value(),
                event.unit(),
                event.eventTimestamp(),
                event.receivedAt(),
                event.sequenceNumber().isPresent() ? event.sequenceNumber().getAsLong() : null,
                event.source());
    }
}
