package com.sentinel.backend.simulation;

import com.sentinel.core.simulation.ScenarioType;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

/** Web-layer request body for {@code POST /api/v1/simulations}. */
public record CreateSimulationRequest(
        @NotBlank String deviceId,
        @NotNull ScenarioType scenarioType,
        @Min(100) long intervalMillis,
        Long randomSeed
) {
}
