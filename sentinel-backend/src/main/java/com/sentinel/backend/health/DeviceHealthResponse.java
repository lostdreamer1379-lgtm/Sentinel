package com.sentinel.backend.health;

import com.sentinel.core.health.DeviceHealth;

import java.util.List;

/** API response shape for a device's health score and its contributing factors. */
public record DeviceHealthResponse(String deviceId, int score, List<HealthFactorResponse> factors) {

    static DeviceHealthResponse from(DeviceHealth health) {
        return new DeviceHealthResponse(
                health.deviceId().toString(),
                health.score(),
                health.factors().stream().map(HealthFactorResponse::from).toList());
    }

    public record HealthFactorResponse(String name, int points, int maxPoints, String explanation) {
        static HealthFactorResponse from(DeviceHealth.HealthFactor factor) {
            return new HealthFactorResponse(factor.name(), factor.points(), factor.maxPoints(), factor.explanation());
        }
    }
}
