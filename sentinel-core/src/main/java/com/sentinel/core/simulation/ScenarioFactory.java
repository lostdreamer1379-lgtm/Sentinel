package com.sentinel.core.simulation;

import java.util.EnumMap;
import java.util.Map;

/**
 * Factory Pattern for {@link SimulationScenario} strategies (product brief
 * Section 2.2: "Factory Pattern for creating simulation strategies"). This
 * earns its place for a concrete reason beyond "the brief asked for it":
 * scenario instances are stateless and thread-safe (no per-simulation
 * mutable state — see each scenario's Javadoc), so they can be constructed
 * once and shared across every running simulation rather than instantiated
 * per simulation run. The factory is where that "construct once, share
 * everywhere" decision lives, rather than scattering {@code new
 * TemperatureSpikeScenario()} calls through {@code SimulationRunner}.
 */
public final class ScenarioFactory {

    private final Map<ScenarioType, SimulationScenario> scenarios = new EnumMap<>(ScenarioType.class);

    public ScenarioFactory() {
        register(new NormalOperationScenario());
        register(new TemperatureSpikeScenario());
        register(new BatteryDrainScenario());
        register(new DeviceDisconnectionScenario());
        register(new VoltageInstabilityScenario());
        register(new SensorMalfunctionScenario());
        register(new HighFrequencyTelemetryScenario());
        register(new RecoveryScenario());
    }

    private void register(SimulationScenario scenario) {
        scenarios.put(scenario.type(), scenario);
    }

    public SimulationScenario get(ScenarioType type) {
        SimulationScenario scenario = scenarios.get(type);
        if (scenario == null) {
            // Defensive: every ScenarioType constant is registered in the constructor above, so
            // this can only happen if a new enum constant is added without a matching scenario
            // class - a programming error, not a runtime/user error, hence IllegalStateException
            // rather than a domain exception.
            throw new IllegalStateException("No SimulationScenario registered for type: " + type);
        }
        return scenario;
    }
}
