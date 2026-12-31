package com.sentinel.core.simulation;

import com.sentinel.core.sensor.Sensor;

import java.util.Optional;
import java.util.random.RandomGenerator;

/**
 * Simulates connectivity loss: generates normal readings for a short warm-up
 * period, then stops generating readings entirely (returns
 * {@link Optional#empty()} for every subsequent tick), simulating a missed
 * heartbeat. This is the scenario that exercises Phase 4's connectivity
 * monitor — a device whose simulation is RUNNING but whose scenario has
 * gone silent is exactly the "missed heartbeat window" condition that
 * marks a device {@code OFFLINE}.
 */
public final class DeviceDisconnectionScenario implements SimulationScenario {

    private static final long TICKS_BEFORE_DISCONNECT = 10;

    private final NormalOperationScenario warmUp = new NormalOperationScenario();

    @Override
    public ScenarioType type() {
        return ScenarioType.DEVICE_DISCONNECTION;
    }

    @Override
    public Optional<Double> nextValue(Sensor sensor, long tick, RandomGenerator random) {
        if (tick < TICKS_BEFORE_DISCONNECT) {
            return warmUp.nextValue(sensor, tick, random);
        }
        return Optional.empty();
    }
}
