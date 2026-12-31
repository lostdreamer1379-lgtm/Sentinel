package com.sentinel.backend.device;

import com.sentinel.core.device.Device;
import com.sentinel.core.device.DeviceStatus;
import com.sentinel.core.device.DeviceType;

import java.time.Instant;
import java.util.List;
import java.util.Set;

/**
 * API response shape for a device, including its sensors. Converted from
 * the domain {@code Device} by {@link #from}, never by exposing the domain
 * object (or the JPA entity) directly over the wire — the API contract and
 * the domain model are allowed to diverge independently.
 */
public record DeviceResponse(
        String id,
        String name,
        String description,
        DeviceType deviceType,
        String location,
        Set<String> tags,
        DeviceStatus status,
        Instant createdAt,
        Instant updatedAt,
        Instant lastSeenAt,
        List<SensorResponse> sensors
) {
    static DeviceResponse from(Device device) {
        return new DeviceResponse(
                device.id().toString(),
                device.name(),
                device.description(),
                device.deviceType(),
                device.location(),
                device.tags(),
                device.status(),
                device.createdAt(),
                device.updatedAt(),
                device.lastSeenAt().orElse(null),
                device.sensors().stream().map(SensorResponse::from).toList());
    }
}
