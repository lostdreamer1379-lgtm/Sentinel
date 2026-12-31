package com.sentinel.core.device;

/**
 * Coarse-grained category of physical (or simulated) device. Used for
 * grouping and filtering in the dashboard; it does not constrain which
 * sensors a device may have — sensor configuration is independent and
 * user-defined, which is what lets a user register an entirely new kind of
 * device without any source code change.
 */
public enum DeviceType {
    GATEWAY,
    SENSOR_NODE,
    CAMERA,
    CONTROLLER,
    WEARABLE,
    VEHICLE_TRACKER,
    ENVIRONMENTAL_STATION,
    OTHER
}
