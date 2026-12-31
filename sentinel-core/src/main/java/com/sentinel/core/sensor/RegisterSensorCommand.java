package com.sentinel.core.sensor;

/**
 * Input to {@code DeviceManagementService.addSensor}. See
 * {@code RegisterDeviceCommand}'s Javadoc for the rationale behind using a
 * command object here instead of positional parameters.
 */
public record RegisterSensorCommand(
        String name,
        MetricType metricType,
        String unit,
        SensorDataType dataType,
        Double minimumValue,
        Double maximumValue,
        Double warningThreshold,
        Double criticalThreshold
) {
}
