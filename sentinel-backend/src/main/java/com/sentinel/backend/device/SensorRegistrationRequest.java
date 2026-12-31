package com.sentinel.backend.device;

import com.sentinel.core.sensor.MetricType;
import com.sentinel.core.sensor.SensorDataType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Web-layer request body for {@code POST /api/v1/devices/{id}/sensors}. */
public record SensorRegistrationRequest(
        @NotBlank @Size(max = 200) String name,
        @NotNull MetricType metricType,
        @Size(max = 30) String unit,
        @NotNull SensorDataType dataType,
        Double minimumValue,
        Double maximumValue,
        Double warningThreshold,
        Double criticalThreshold
) {
}
