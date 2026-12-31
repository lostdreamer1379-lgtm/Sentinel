package com.sentinel.core.anomaly;

import java.util.UUID;

public record AnomalyId(UUID value) {

    public AnomalyId {
        if (value == null) {
            throw new IllegalArgumentException("Anomaly id must not be null");
        }
    }

    public static AnomalyId generate() {
        return new AnomalyId(UUID.randomUUID());
    }

    public static AnomalyId fromString(String value) {
        return new AnomalyId(UUID.fromString(value));
    }

    @Override
    public String toString() {
        return value.toString();
    }
}
