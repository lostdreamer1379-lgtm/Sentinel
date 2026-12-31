package com.sentinel.core.anomaly;

public enum AnomalyRule {
    THRESHOLD_VIOLATION,
    SPIKE,
    SUSTAINED_VIOLATION,
    MISSING_HEARTBEAT,
    STALE_TELEMETRY,
    SENSOR_MALFUNCTION,
    BATTERY_DEPLETION
}
