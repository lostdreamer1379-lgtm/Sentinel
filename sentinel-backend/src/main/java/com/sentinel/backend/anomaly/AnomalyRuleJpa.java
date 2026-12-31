package com.sentinel.backend.anomaly;

public enum AnomalyRuleJpa {
    THRESHOLD_VIOLATION,
    SPIKE,
    SUSTAINED_VIOLATION,
    MISSING_HEARTBEAT,
    STALE_TELEMETRY,
    SENSOR_MALFUNCTION,
    BATTERY_DEPLETION
}
