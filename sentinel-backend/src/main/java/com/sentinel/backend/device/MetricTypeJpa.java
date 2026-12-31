package com.sentinel.backend.device;

/** Persistence-side mirror of {@code com.sentinel.core.sensor.MetricType}. See {@link DeviceStatusJpa} for rationale. */
public enum MetricTypeJpa {
    TEMPERATURE,
    HUMIDITY,
    PRESSURE,
    VOLTAGE,
    CURRENT,
    POWER,
    BATTERY_PERCENTAGE,
    VIBRATION,
    CO2,
    CUSTOM
}
