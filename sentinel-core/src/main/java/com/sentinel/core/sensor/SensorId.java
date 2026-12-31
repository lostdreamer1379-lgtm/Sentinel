package com.sentinel.core.sensor;

import java.util.Objects;
import java.util.UUID;

/**
 * Type-safe identifier for a {@link Sensor}. See {@code DeviceId} for the
 * rationale behind wrapping identifiers instead of passing raw UUIDs.
 */
public record SensorId(UUID value) {

    public SensorId {
        Objects.requireNonNull(value, "SensorId value must not be null");
    }

    public static SensorId generate() {
        return new SensorId(UUID.randomUUID());
    }

    public static SensorId fromString(String raw) {
        Objects.requireNonNull(raw, "raw id string must not be null");
        try {
            return new SensorId(UUID.fromString(raw));
        } catch (IllegalArgumentException ex) {
            throw new IllegalArgumentException("Invalid SensorId format: " + raw, ex);
        }
    }

    @Override
    public String toString() {
        return value.toString();
    }
}
