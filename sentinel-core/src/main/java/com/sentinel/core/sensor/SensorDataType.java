package com.sentinel.core.sensor;

/**
 * The shape of the raw value a sensor reports. Threshold-based anomaly
 * detection (Phase 5) only makes sense for {@link #NUMERIC} and
 * {@link #INTEGER} sensors; {@link #BOOLEAN} sensors use presence/absence
 * rules instead. Declaring this up front keeps that distinction explicit
 * in the domain model rather than inferred from values at runtime.
 */
public enum SensorDataType {
    NUMERIC,
    INTEGER,
    BOOLEAN
}
