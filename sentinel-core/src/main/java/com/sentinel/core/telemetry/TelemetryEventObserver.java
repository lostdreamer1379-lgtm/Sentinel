package com.sentinel.core.telemetry;

import com.sentinel.core.device.Device;
import com.sentinel.core.sensor.Sensor;

import java.util.Optional;

/**
 * Extension point invoked for each newly persisted event. The previous
 * reading is supplied from before persistence so deterministic detectors
 * can compare readings without bypassing the shared telemetry pipeline.
 */
@FunctionalInterface
public interface TelemetryEventObserver {

    void onAccepted(Device device, Sensor sensor, TelemetryEvent event, Optional<TelemetryEvent> previousEvent);

    static TelemetryEventObserver noop() {
        return (device, sensor, event, previousEvent) -> { };
    }
}
