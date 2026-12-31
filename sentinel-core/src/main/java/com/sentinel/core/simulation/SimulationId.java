package com.sentinel.core.simulation;

import java.util.Objects;
import java.util.UUID;

/** Type-safe identifier for a {@link Simulation}. See {@code DeviceId}'s Javadoc for the rationale. */
public record SimulationId(UUID value) {

    public SimulationId {
        Objects.requireNonNull(value, "SimulationId value must not be null");
    }

    public static SimulationId generate() {
        return new SimulationId(UUID.randomUUID());
    }

    public static SimulationId fromString(String raw) {
        Objects.requireNonNull(raw, "raw id string must not be null");
        try {
            return new SimulationId(UUID.fromString(raw));
        } catch (IllegalArgumentException ex) {
            throw new IllegalArgumentException("Invalid SimulationId format: " + raw, ex);
        }
    }

    @Override
    public String toString() {
        return value.toString();
    }
}
