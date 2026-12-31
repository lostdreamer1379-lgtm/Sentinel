package com.sentinel.core.simulation;

import com.sentinel.core.sensor.Sensor;

/**
 * Strategy interface for generating one simulated reading per scheduled
 * tick. This is the Strategy Pattern the product brief calls for (Section
 * 2.2: "Strategy Pattern for simulation scenarios"), and it earns its
 * place for a concrete reason: each built-in scenario (Section 5.2 —
 * normal operation, temperature spike, battery drain, disconnection,
 * voltage instability, sensor malfunction, high-frequency, recovery)
 * generates its next value by a genuinely different algorithm (small random
 * jitter around a baseline; a monotonic ramp; a sawtooth; literal
 * non-generation to simulate silence), and the thing that varies —
 * "how do I compute the next reading" — is exactly what Strategy exists to
 * encapsulate behind one interface, so {@code SimulationRunner} (Phase 3
 * Batch 3) can swap scenarios without an if/else chain over
 * {@code ScenarioType}.
 *
 * <p>A scenario is given the sensor it is generating a reading for (so it
 * can reference the sensor's configured min/max/thresholds — a temperature
 * spike scenario ramps toward the sensor's own critical threshold, not a
 * hardcoded number) and the tick index since the simulation started
 * (so a scenario can implement time-based behavior, like "disconnect after
 * tick 20," deterministically).</p>
 */
public interface SimulationScenario {

    ScenarioType type();

    /**
     * Computes the next reading for the given sensor at the given tick.
     * Returns {@link java.util.Optional#empty()} to simulate a missed
     * heartbeat / no reading this tick — this is how
     * {@link DeviceDisconnectionScenario} and the silent phase of
     * {@link SensorMalfunctionScenario} represent "nothing was reported,"
     * which is itself meaningful simulated behavior (Phase 4's
     * connectivity monitor should notice the gap), not an error.
     */
    java.util.Optional<Double> nextValue(Sensor sensor, long tick, java.util.random.RandomGenerator random);
}
