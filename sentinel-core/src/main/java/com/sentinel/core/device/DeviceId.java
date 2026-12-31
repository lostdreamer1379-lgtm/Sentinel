package com.sentinel.core.device;

import java.util.Objects;
import java.util.UUID;

/**
 * Type-safe identifier for a {@link Device}.
 *
 * <p>Implemented as a Java {@code record} rather than a raw {@link UUID} field
 * scattered across the codebase. This is a deliberate domain-modelling choice:
 * once there are several kinds of IDs in the system (device, sensor, incident,
 * command...) a bare {@code UUID} parameter gives the compiler no way to stop
 * you from passing a sensor ID where a device ID was expected. Wrapping each
 * ID in its own type turns that mistake into a compile error instead of a
 * runtime bug.</p>
 *
 * <p>Records give us immutability, {@code equals}/{@code hashCode}, and a
 * readable {@code toString} for free, which is exactly what a value object
 * needs and nothing more.</p>
 */
public record DeviceId(UUID value) {

    public DeviceId {
        Objects.requireNonNull(value, "DeviceId value must not be null");
    }

    /** Generates a new, random device identifier. */
    public static DeviceId generate() {
        return new DeviceId(UUID.randomUUID());
    }

    /** Parses a device identifier from its canonical string form. */
    public static DeviceId fromString(String raw) {
        Objects.requireNonNull(raw, "raw id string must not be null");
        try {
            return new DeviceId(UUID.fromString(raw));
        } catch (IllegalArgumentException ex) {
            throw new IllegalArgumentException("Invalid DeviceId format: " + raw, ex);
        }
    }

    @Override
    public String toString() {
        return value.toString();
    }
}
