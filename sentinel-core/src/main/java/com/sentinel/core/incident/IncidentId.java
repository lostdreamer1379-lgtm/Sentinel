package com.sentinel.core.incident;

import java.util.UUID;

public record IncidentId(UUID value) {

    public IncidentId {
        if (value == null) {
            throw new IllegalArgumentException("Incident id must not be null");
        }
    }

    public static IncidentId generate() {
        return new IncidentId(UUID.randomUUID());
    }

    public static IncidentId fromString(String value) {
        return new IncidentId(UUID.fromString(value));
    }

    @Override
    public String toString() {
        return value.toString();
    }
}
