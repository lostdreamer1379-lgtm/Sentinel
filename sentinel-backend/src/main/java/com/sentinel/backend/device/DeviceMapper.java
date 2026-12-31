package com.sentinel.backend.device;

import com.sentinel.core.device.Device;
import com.sentinel.core.device.DeviceId;
import com.sentinel.core.device.DeviceStatus;
import com.sentinel.core.device.DeviceType;
import com.sentinel.core.sensor.MetricType;
import com.sentinel.core.sensor.Sensor;
import com.sentinel.core.sensor.SensorDataType;
import com.sentinel.core.sensor.SensorId;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Converts between the framework-free domain model ({@code Device},
 * {@code Sensor}) and their JPA persistence counterparts
 * ({@link DeviceEntity}, {@link SensorEntity}).
 *
 * <p>This mapper is the entire cost — and entire payoff — of keeping
 * sentinel-core free of persistence annotations. The cost is this explicit,
 * slightly repetitive translation code. The payoff is that
 * {@code DeviceManagementServiceTest} runs with zero Spring context and
 * zero database, and that sentinel-core's domain invariants (blank-name
 * checks, threshold ordering, state transition rules) are enforced in
 * exactly one place regardless of whether a {@code Device} came from a
 * database row, an in-memory test fake, or a future second persistence
 * technology.</p>
 */
@Component
class DeviceMapper {

    Device toDomain(DeviceEntity entity) {
        Device device = Device.reconstruct(
                new DeviceId(entity.getId()),
                entity.getName(),
                entity.getDescription(),
                toDomainDeviceType(entity.getDeviceType()),
                entity.getLocation(),
                entity.getTags(),
                toDomainStatus(entity.getStatus()),
                entity.getCreatedAt(),
                entity.getUpdatedAt(),
                entity.getLastSeenAt());

        for (SensorEntity sensorEntity : entity.getSensors()) {
            device.attachSensor(toDomainSensor(sensorEntity, device.id()));
        }
        return device;
    }

    DeviceEntity toEntity(Device device) {
        DeviceEntity entity = new DeviceEntity(
                device.id().value(),
                device.name(),
                device.description(),
                toJpaDeviceType(device.deviceType()),
                device.location(),
                toJpaStatus(device.status()),
                device.createdAt(),
                device.updatedAt(),
                device.lastSeenAt().orElse(null),
                device.tags());

        List<SensorEntity> sensorEntities = device.sensors().stream().map(this::toSensorEntity).toList();
        entity.replaceSensors(sensorEntities);
        return entity;
    }

    private Sensor toDomainSensor(SensorEntity entity, DeviceId deviceId) {
        return Sensor.reconstruct(
                new SensorId(entity.getId()),
                deviceId,
                entity.getName(),
                toDomainMetricType(entity.getMetricType()),
                entity.getUnit(),
                toDomainDataType(entity.getDataType()),
                entity.getMinimumValue(),
                entity.getMaximumValue(),
                entity.getWarningThreshold(),
                entity.getCriticalThreshold(),
                entity.isEnabled());
    }

    private SensorEntity toSensorEntity(Sensor sensor) {
        return new SensorEntity(
                sensor.id().value(),
                sensor.name(),
                toJpaMetricType(sensor.metricType()),
                sensor.unit(),
                toJpaDataType(sensor.dataType()),
                sensor.minimumValue(),
                sensor.maximumValue(),
                sensor.warningThreshold(),
                sensor.criticalThreshold(),
                sensor.enabled());
    }

    // --- enum translations: deliberately explicit switch expressions, not .valueOf(name())
    // name-matching, so a renamed constant on either side fails to compile instead of failing
    // silently at runtime. ---

    private DeviceStatus toDomainStatus(DeviceStatusJpa status) {
        return switch (status) {
            case PENDING -> DeviceStatus.PENDING;
            case ONLINE -> DeviceStatus.ONLINE;
            case OFFLINE -> DeviceStatus.OFFLINE;
            case DISABLED -> DeviceStatus.DISABLED;
            case ARCHIVED -> DeviceStatus.ARCHIVED;
        };
    }

    private DeviceStatusJpa toJpaStatus(DeviceStatus status) {
        return switch (status) {
            case PENDING -> DeviceStatusJpa.PENDING;
            case ONLINE -> DeviceStatusJpa.ONLINE;
            case OFFLINE -> DeviceStatusJpa.OFFLINE;
            case DISABLED -> DeviceStatusJpa.DISABLED;
            case ARCHIVED -> DeviceStatusJpa.ARCHIVED;
        };
    }

    private DeviceType toDomainDeviceType(DeviceTypeJpa type) {
        return switch (type) {
            case GATEWAY -> DeviceType.GATEWAY;
            case SENSOR_NODE -> DeviceType.SENSOR_NODE;
            case CAMERA -> DeviceType.CAMERA;
            case CONTROLLER -> DeviceType.CONTROLLER;
            case WEARABLE -> DeviceType.WEARABLE;
            case VEHICLE_TRACKER -> DeviceType.VEHICLE_TRACKER;
            case ENVIRONMENTAL_STATION -> DeviceType.ENVIRONMENTAL_STATION;
            case OTHER -> DeviceType.OTHER;
        };
    }

    private DeviceTypeJpa toJpaDeviceType(DeviceType type) {
        return switch (type) {
            case GATEWAY -> DeviceTypeJpa.GATEWAY;
            case SENSOR_NODE -> DeviceTypeJpa.SENSOR_NODE;
            case CAMERA -> DeviceTypeJpa.CAMERA;
            case CONTROLLER -> DeviceTypeJpa.CONTROLLER;
            case WEARABLE -> DeviceTypeJpa.WEARABLE;
            case VEHICLE_TRACKER -> DeviceTypeJpa.VEHICLE_TRACKER;
            case ENVIRONMENTAL_STATION -> DeviceTypeJpa.ENVIRONMENTAL_STATION;
            case OTHER -> DeviceTypeJpa.OTHER;
        };
    }

    private MetricType toDomainMetricType(MetricTypeJpa type) {
        return switch (type) {
            case TEMPERATURE -> MetricType.TEMPERATURE;
            case HUMIDITY -> MetricType.HUMIDITY;
            case PRESSURE -> MetricType.PRESSURE;
            case VOLTAGE -> MetricType.VOLTAGE;
            case CURRENT -> MetricType.CURRENT;
            case POWER -> MetricType.POWER;
            case BATTERY_PERCENTAGE -> MetricType.BATTERY_PERCENTAGE;
            case VIBRATION -> MetricType.VIBRATION;
            case CO2 -> MetricType.CO2;
            case CUSTOM -> MetricType.CUSTOM;
        };
    }

    private MetricTypeJpa toJpaMetricType(MetricType type) {
        return switch (type) {
            case TEMPERATURE -> MetricTypeJpa.TEMPERATURE;
            case HUMIDITY -> MetricTypeJpa.HUMIDITY;
            case PRESSURE -> MetricTypeJpa.PRESSURE;
            case VOLTAGE -> MetricTypeJpa.VOLTAGE;
            case CURRENT -> MetricTypeJpa.CURRENT;
            case POWER -> MetricTypeJpa.POWER;
            case BATTERY_PERCENTAGE -> MetricTypeJpa.BATTERY_PERCENTAGE;
            case VIBRATION -> MetricTypeJpa.VIBRATION;
            case CO2 -> MetricTypeJpa.CO2;
            case CUSTOM -> MetricTypeJpa.CUSTOM;
        };
    }

    private SensorDataType toDomainDataType(SensorDataTypeJpa type) {
        return switch (type) {
            case NUMERIC -> SensorDataType.NUMERIC;
            case INTEGER -> SensorDataType.INTEGER;
            case BOOLEAN -> SensorDataType.BOOLEAN;
        };
    }

    private SensorDataTypeJpa toJpaDataType(SensorDataType type) {
        return switch (type) {
            case NUMERIC -> SensorDataTypeJpa.NUMERIC;
            case INTEGER -> SensorDataTypeJpa.INTEGER;
            case BOOLEAN -> SensorDataTypeJpa.BOOLEAN;
        };
    }
}
