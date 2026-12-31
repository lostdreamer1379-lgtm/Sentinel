package com.sentinel.backend.simulation;

import com.sentinel.core.simulation.ScenarioType;
import jakarta.validation.constraints.NotNull;

/** Web-layer request body for {@code POST /api/v1/simulations/{id}/scenario}. */
public record ScenarioChangeRequest(@NotNull ScenarioType scenarioType) {
}
