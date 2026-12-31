package com.sentinel.backend.telemetry;

/** Persistence-side mirror of {@code com.sentinel.core.telemetry.TelemetrySource}. See device package's DeviceStatusJpa for rationale. */
public enum TelemetrySourceJpa {
    SIMULATOR,
    DEVICE
}
