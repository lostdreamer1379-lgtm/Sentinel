package com.sentinel.backend.device;

/** Persistence-side mirror of {@code com.sentinel.core.sensor.SensorDataType}. See {@link DeviceStatusJpa} for rationale. */
public enum SensorDataTypeJpa {
    NUMERIC,
    INTEGER,
    BOOLEAN
}
