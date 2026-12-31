package com.sentinel.backend.simulation;

import com.sentinel.core.simulation.ScenarioType;
import com.sentinel.core.simulation.Simulation;
import com.sentinel.core.simulation.SimulationStatus;

import java.time.Instant;

/** API response shape for a simulation. */
public record SimulationResponse(
        String id,
        String deviceId,
        ScenarioType scenarioType,
        SimulationStatus status,
        long intervalMillis,
        Instant createdAt,
        Instant startedAt,
        Instant stoppedAt,
        long generatedCount,
        long processedCount,
        long failedCount,
        Long randomSeed
) {
    static SimulationResponse from(Simulation simulation) {
        return new SimulationResponse(
                simulation.id().toString(),
                simulation.deviceId().toString(),
                simulation.scenarioType(),
                simulation.status(),
                simulation.interval().toMillis(),
                simulation.createdAt(),
                simulation.startedAt().orElse(null),
                simulation.stoppedAt().orElse(null),
                simulation.generatedCount(),
                simulation.processedCount(),
                simulation.failedCount(),
                simulation.randomSeed().orElse(null));
    }
}
