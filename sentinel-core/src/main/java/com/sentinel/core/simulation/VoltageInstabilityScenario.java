package com.sentinel.core.simulation;

import com.sentinel.core.sensor.Sensor;

import java.util.Optional;
import java.util.random.RandomGenerator;

/**
 * Generates fluctuating readings with much larger swings than
 * {@link NormalOperationScenario}'s jitter — simulating an unstable power
 * supply rather than a single directional trend (spike/drain). Each tick's
 * value is independently drawn across a wide portion of the sensor's range,
 * rather than smoothly varying from the previous tick, which is what makes
 * this read as "unstable" rather than "trending."
 */
public final class VoltageInstabilityScenario implements SimulationScenario {

    /** Fraction of the sensor's range swung per tick - much larger than normal operation's 3% jitter. */
    private static final double SWING_FRACTION = 0.35;

    @Override
    public ScenarioType type() {
        return ScenarioType.VOLTAGE_INSTABILITY;
    }

    @Override
    public Optional<Double> nextValue(Sensor sensor, long tick, RandomGenerator random) {
        double baseline = NormalOperationScenario.baseline(sensor);
        double range = NormalOperationScenario.rangeWidth(sensor);
        double swing = (random.nextDouble() - 0.5) * 2 * (range * SWING_FRACTION);
        return Optional.of(NormalOperationScenario.clampToRange(sensor, baseline + swing));
    }
}
