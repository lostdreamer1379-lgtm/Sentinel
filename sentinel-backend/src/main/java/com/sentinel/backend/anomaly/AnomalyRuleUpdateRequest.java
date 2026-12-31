package com.sentinel.backend.anomaly;

import jakarta.validation.constraints.NotNull;

public record AnomalyRuleUpdateRequest(@NotNull Boolean enabled) {
}
