package com.sentinel.core.telemetry;

import java.util.Objects;
import java.util.UUID;

/** Type-safe identifier for a {@link TelemetryEvent}. See {@code DeviceId}'s Javadoc for the rationale. */
public record TelemetryEventId(UUID value) {

    public TelemetryEventId {
        Objects.requireNonNull(value, "TelemetryEventId value must not be null");
    }

    public static TelemetryEventId generate() {
        return new TelemetryEventId(UUID.randomUUID());
    }

    public static TelemetryEventId fromString(String raw) {
        Objects.requireNonNull(raw, "raw id string must not be null");
        try {
            return new TelemetryEventId(UUID.fromString(raw));
        } catch (IllegalArgumentException ex) {
            throw new IllegalArgumentException("Invalid TelemetryEventId format: " + raw, ex);
        }
    }

    @Override
    public String toString() {
        return value.toString();
    }
}
