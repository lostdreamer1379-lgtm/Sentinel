package com.sentinel.backend.device;

import com.sentinel.core.sensor.MetricType;
import com.sentinel.core.sensor.Sensor;
import com.sentinel.core.sensor.SensorDataType;

/** API response shape for a sensor, returned nested inside {@link DeviceResponse}. */
public record SensorResponse(
        String id,
        String deviceId,
        String name,
        MetricType metricType,
        String unit,
        SensorDataType dataType,
        Double minimumValue,
        Double maximumValue,
        Double warningThreshold,
        Double criticalThreshold,
        boolean enabled
) {
    static SensorResponse from(Sensor sensor) {
        return new SensorResponse(
                sensor.id().toString(),
                sensor.deviceId().toString(),
                sensor.name(),
                sensor.metricType(),
                sensor.unit(),
                sensor.dataType(),
                sensor.minimumValue(),
                sensor.maximumValue(),
                sensor.warningThreshold(),
                sensor.criticalThreshold(),
                sensor.enabled());
    }
}
