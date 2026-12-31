package com.sentinel.core.simulation;

import com.sentinel.core.sensor.Sensor;

import java.util.Optional;
import java.util.random.RandomGenerator;

/**
 * Gradually increases the reading, crossing the sensor's warning threshold
 * and eventually its critical threshold — per the product brief's Section
 * 5.2 description verbatim. Despite the name, this scenario is not
 * temperature-specific: it ramps whatever metric the sensor measures
 * upward, which is the correct generalization since "spike" scenarios make
 * sense for any ascending-danger metric (temperature, pressure, CO2,
 * vibration), and the Strategy is selected per-sensor by the simulation
 * configuration, not hardcoded to a metric type.
 */
public final class TemperatureSpikeScenario implements SimulationScenario {

    /** Ticks to ramp from baseline to roughly 15% past the critical threshold. */
    private static final long RAMP_DURATION_TICKS = 30;

    @Override
    public ScenarioType type() {
        return ScenarioType.TEMPERATURE_SPIKE;
    }

    @Override
    public Optional<Double> nextValue(Sensor sensor, long tick, RandomGenerator random) {
        double baseline = NormalOperationScenario.baseline(sensor);
        double target = targetPeak(sensor, baseline);

        double progress = Math.min(1.0, (double) tick / RAMP_DURATION_TICKS);
        double ramped = baseline + (target - baseline) * progress;

        // Small jitter even while ramping, so the curve isn't a perfectly straight line -
        // a real sensor's climb is never perfectly smooth.
        double jitter = (random.nextDouble() - 0.5) * 2 * (Math.abs(target - baseline) * 0.02);
        return Optional.of(ramped + jitter);
    }

    private double targetPeak(Sensor sensor, double baseline) {
        if (sensor.criticalThreshold() != null) {
            return sensor.criticalThreshold() * 1.15;
        }
        if (sensor.warningThreshold() != null) {
            return sensor.warningThreshold() * 1.3;
        }
        return baseline * 2;
    }
}
