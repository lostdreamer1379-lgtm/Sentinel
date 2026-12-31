package com.sentinel.core.simulation;

import com.sentinel.core.device.DeviceId;

import java.time.Duration;

/** Input to {@link SimulationManagementService#createSimulation}. */
public record CreateSimulationCommand(DeviceId deviceId, ScenarioType scenarioType, Duration interval, Long randomSeed) {
}
