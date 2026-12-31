package com.sentinel.backend.anomaly;

import com.sentinel.core.anomaly.AnomalyDetectionConfig;
import com.sentinel.core.anomaly.AnomalyRule;
import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;
import java.util.Set;

@ConfigurationProperties(prefix = "sentinel.anomaly-detection")
public record AnomalyDetectionProperties(
        Set<AnomalyRule> enabledRules,
        double spikeAbsoluteDelta,
        double spikeRelativeDelta,
        int sustainedReadings,
        long staleTelemetryMinutes,
        long heartbeatTimeoutSeconds,
        double batteryCriticalPercent
) {
    public AnomalyDetectionConfig toConfig() {
        return new AnomalyDetectionConfig(enabledRules, spikeAbsoluteDelta, spikeRelativeDelta,
                sustainedReadings, Duration.ofMinutes(staleTelemetryMinutes),
                Duration.ofSeconds(heartbeatTimeoutSeconds), batteryCriticalPercent);
    }
}
