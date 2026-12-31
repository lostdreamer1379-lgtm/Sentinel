package com.sentinel.core.simulation;

import com.sentinel.core.sensor.Sensor;

import java.util.Optional;
import java.util.random.RandomGenerator;

/**
 * Generates normal-operation-shaped readings. This scenario is deliberately
 * not where "high frequency" is implemented — the product brief describes
 * it as "Generate events rapidly to test processing throughput and
 * backpressure" (Section 5.2), and *rate* is a property of the
 * {@code Simulation}'s configured generation interval (how often the
 * scheduler ticks), not of what value gets generated per tick. Reusing
 * {@link NormalOperationScenario}'s value-generation logic here, selected
 * alongside a short interval at the {@code Simulation} level, is the
 * correct separation of concerns: this class answers "what value," the
 * simulation's interval configuration answers "how often" — conflating the
 * two into one scenario class would duplicate {@code NormalOperationScenario}
 * for no benefit.
 */
public final class HighFrequencyTelemetryScenario implements SimulationScenario {

    private final NormalOperationScenario delegate = new NormalOperationScenario();

    @Override
    public ScenarioType type() {
        return ScenarioType.HIGH_FREQUENCY_TELEMETRY;
    }

    @Override
    public Optional<Double> nextValue(Sensor sensor, long tick, RandomGenerator random) {
        return delegate.nextValue(sensor, tick, random);
    }
}
