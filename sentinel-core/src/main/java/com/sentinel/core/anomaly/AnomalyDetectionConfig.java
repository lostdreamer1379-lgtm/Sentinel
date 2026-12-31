package com.sentinel.core.anomaly;

import java.time.Duration;
import java.util.Objects;
import java.util.Set;

/** Tunable deterministic rule parameters; infrastructure supplies deployment-specific values. */
public record AnomalyDetectionConfig(
        Set<AnomalyRule> enabledRules,
        double spikeAbsoluteDelta,
        double spikeRelativeDelta,
        int sustainedReadings,
        Duration staleTelemetryAfter,
        Duration heartbeatTimeout,
        double batteryCriticalPercent
) {
    public AnomalyDetectionConfig {
        enabledRules = Set.copyOf(Objects.requireNonNull(enabledRules, "enabledRules must not be null"));
        if (!Double.isFinite(spikeAbsoluteDelta) || spikeAbsoluteDelta <= 0) {
            throw new IllegalArgumentException("spikeAbsoluteDelta must be finite and positive");
        }
        if (!Double.isFinite(spikeRelativeDelta) || spikeRelativeDelta < 0) {
            throw new IllegalArgumentException("spikeRelativeDelta must be finite and non-negative");
        }
        if (sustainedReadings < 2) {
            throw new IllegalArgumentException("sustainedReadings must be at least 2");
        }
        Objects.requireNonNull(staleTelemetryAfter, "staleTelemetryAfter must not be null");
        Objects.requireNonNull(heartbeatTimeout, "heartbeatTimeout must not be null");
        if (staleTelemetryAfter.isNegative() || staleTelemetryAfter.isZero()
                || heartbeatTimeout.isNegative() || heartbeatTimeout.isZero()) {
            throw new IllegalArgumentException("Telemetry and heartbeat durations must be positive");
        }
        if (!Double.isFinite(batteryCriticalPercent) || batteryCriticalPercent < 0 || batteryCriticalPercent > 100) {
            throw new IllegalArgumentException("batteryCriticalPercent must be between 0 and 100");
        }
    }

    public static AnomalyDetectionConfig defaults() {
        return new AnomalyDetectionConfig(Set.of(AnomalyRule.values()), 10.0, 0.5, 3,
                Duration.ofMinutes(30), Duration.ofMinutes(2), 10.0);
    }

    public boolean isEnabled(AnomalyRule rule) {
        return enabledRules.contains(rule);
    }
}
