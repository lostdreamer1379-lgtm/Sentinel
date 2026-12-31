package com.sentinel.core.anomaly;

import com.sentinel.core.device.DeviceId;

public record AnomalyQuery(DeviceId deviceId, AnomalySeverity severity, Boolean active) {
}
