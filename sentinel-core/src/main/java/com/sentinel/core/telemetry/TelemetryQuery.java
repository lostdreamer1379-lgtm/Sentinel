package com.sentinel.core.telemetry;

import com.sentinel.core.device.DeviceId;
import com.sentinel.core.sensor.SensorId;

import java.time.Instant;

/**
 * Filter/pagination parameters for historical telemetry queries (product
 * brief Section 5.3: "Provide historical telemetry queries with: Device
 * filters, Sensor filters, Metric filters, Time ranges, Pagination,
 * Aggregations"). Metric-type filtering and aggregation are left for the
 * {@code TelemetryRepository} implementation to add as query methods once
 * Phase 4 needs them — this record covers what Phase 3's simulator
 * inspection view actually requires: device, sensor, and time range.
 *
 * <p>All fields are optional (nullable) except pagination — a fully empty
 * query returns the most recent events across the whole fleet, which is
 * the sensible default for "show me what's happening right now."</p>
 */
public record TelemetryQuery(
        DeviceId deviceId,
        SensorId sensorId,
        Instant from,
        Instant to,
        int page,
        int pageSize
) {
    public TelemetryQuery {
        if (page < 0) {
            throw new IllegalArgumentException("page must not be negative");
        }
        if (pageSize <= 0 || pageSize > 500) {
            throw new IllegalArgumentException("pageSize must be between 1 and 500");
        }
    }

    public static TelemetryQuery forDevice(DeviceId deviceId, int page, int pageSize) {
        return new TelemetryQuery(deviceId, null, null, null, page, pageSize);
    }

    public static TelemetryQuery forSensor(SensorId sensorId, int page, int pageSize) {
        return new TelemetryQuery(null, sensorId, null, null, page, pageSize);
    }
}
