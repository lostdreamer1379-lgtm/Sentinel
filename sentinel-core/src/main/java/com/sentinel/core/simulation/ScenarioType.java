package com.sentinel.core.simulation;

/**
 * The built-in simulation scenarios from the product brief's Section 5.2.
 * Each value corresponds to one {@link SimulationScenario} strategy
 * implementation, selected by {@link ScenarioFactory}.
 */
public enum ScenarioType {
    NORMAL_OPERATION,
    TEMPERATURE_SPIKE,
    BATTERY_DRAIN,
    DEVICE_DISCONNECTION,
    VOLTAGE_INSTABILITY,
    SENSOR_MALFUNCTION,
    HIGH_FREQUENCY_TELEMETRY,
    RECOVERY
}
