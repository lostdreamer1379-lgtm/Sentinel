package com.sentinel.backend.device;

/** Persistence-side mirror of {@code com.sentinel.core.device.DeviceType}. See {@link DeviceStatusJpa} for rationale. */
public enum DeviceTypeJpa {
    GATEWAY,
    SENSOR_NODE,
    CAMERA,
    CONTROLLER,
    WEARABLE,
    VEHICLE_TRACKER,
    ENVIRONMENTAL_STATION,
    OTHER
}
