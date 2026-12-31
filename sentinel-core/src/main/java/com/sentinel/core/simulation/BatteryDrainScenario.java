package com.sentinel.core.simulation;

import com.sentinel.core.sensor.Sensor;

import java.util.Optional;
import java.util.random.RandomGenerator;

/**
 * Gradually decreases the reading from the sensor's maximum (or 100.0 when
 * no maximum is configured) down toward its minimum (or 0.0), simulating
 * battery depletion. Unlike {@link TemperatureSpikeScenario}'s ramp toward
 * a threshold, this scenario ramps toward the sensor's configured floor
 * regardless of thresholds, because depletion has a hard physical limit
 * (empty) that thresholds merely warn about on the way there.
 */
public final class BatteryDrainScenario implements SimulationScenario {

    private static final long DRAIN_DURATION_TICKS = 50;

    @Override
    public ScenarioType type() {
        return ScenarioType.BATTERY_DRAIN;
    }

    @Override
    public Optional<Double> nextValue(Sensor sensor, long tick, RandomGenerator random) {
        double start = sensor.maximumValue() != null ? sensor.maximumValue() : 100.0;
        double floor = sensor.minimumValue() != null ? sensor.minimumValue() : 0.0;

        double progress = Math.min(1.0, (double) tick / DRAIN_DURATION_TICKS);
        double value = start - (start - floor) * progress;

        double jitter = (random.nextDouble() - 0.5) * 2 * ((start - floor) * 0.01);
        return Optional.of(Math.max(floor, value + jitter));
    }
}
