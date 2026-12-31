package com.sentinel.backend.simulation;

/** Persistence-side mirror of {@code com.sentinel.core.simulation.ScenarioType}. */
public enum ScenarioTypeJpa {
    NORMAL_OPERATION,
    TEMPERATURE_SPIKE,
    BATTERY_DRAIN,
    DEVICE_DISCONNECTION,
    VOLTAGE_INSTABILITY,
    SENSOR_MALFUNCTION,
    HIGH_FREQUENCY_TELEMETRY,
    RECOVERY
}
