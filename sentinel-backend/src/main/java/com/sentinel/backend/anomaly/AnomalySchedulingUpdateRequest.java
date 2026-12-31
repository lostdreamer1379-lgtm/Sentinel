package com.sentinel.backend.anomaly;

import jakarta.validation.constraints.NotNull;

public record AnomalySchedulingUpdateRequest(
        @NotNull AnomalySchedulingMode mode,
        @NotNull AnomalySchedulingAlgorithm algorithm
) {
}
