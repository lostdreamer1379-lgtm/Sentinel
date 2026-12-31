package com.sentinel.core.simulation;

import com.sentinel.core.sensor.Sensor;

import java.util.Optional;
import java.util.random.RandomGenerator;

/**
 * Generates stable readings with small, realistic jitter around the
 * sensor's configured range midpoint (or around a sensible default when no
 * range is configured). This is the default, "nothing is wrong" scenario —
 * every other scenario is a deliberate deviation from this baseline.
 */
public final class NormalOperationScenario implements SimulationScenario {

    /** Jitter as a fraction of the sensor's configured range (min to max); keeps the Strategy generic across metric types rather than a metric-specific magic number. */
    private static final double JITTER_FRACTION = 0.03;

    @Override
    public ScenarioType type() {
        return ScenarioType.NORMAL_OPERATION;
    }

    @Override
    public Optional<Double> nextValue(Sensor sensor, long tick, RandomGenerator random) {
        double baseline = baseline(sensor);
        double range = rangeWidth(sensor);
        double jitter = (random.nextDouble() - 0.5) * 2 * (range * JITTER_FRACTION);
        return Optional.of(clampToRange(sensor, baseline + jitter));
    }

    static double baseline(Sensor sensor) {
        if (sensor.minimumValue() != null && sensor.maximumValue() != null) {
            return (sensor.minimumValue() + sensor.maximumValue()) / 2.0;
        }
        if (sensor.warningThreshold() != null) {
            // No explicit range: sit comfortably below the warning threshold rather than at an
            // arbitrary constant, so "normal" is actually normal relative to this sensor's own config.
            return sensor.warningThreshold() * 0.6;
        }
        return 50.0;
    }

    static double rangeWidth(Sensor sensor) {
        if (sensor.minimumValue() != null && sensor.maximumValue() != null) {
            return sensor.maximumValue() - sensor.minimumValue();
        }
        return 20.0;
    }

    static double clampToRange(Sensor sensor, double value) {
        if (sensor.minimumValue() != null && value < sensor.minimumValue()) {
            return sensor.minimumValue();
        }
        if (sensor.maximumValue() != null && value > sensor.maximumValue()) {
            return sensor.maximumValue();
        }
        return value;
    }
}
