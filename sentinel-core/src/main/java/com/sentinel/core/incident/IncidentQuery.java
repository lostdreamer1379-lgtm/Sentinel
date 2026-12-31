package com.sentinel.core.incident;

import com.sentinel.core.device.DeviceId;

public record IncidentQuery(DeviceId deviceId, IncidentSeverity severity, IncidentStatus status) {
}
