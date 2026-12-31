package com.sentinel.backend.anomaly;

import com.sentinel.core.anomaly.AnomalyDetectionConfig;
import com.sentinel.core.anomaly.AnomalyRule;

import java.util.List;
import java.util.Map;

public record AnomalyRuleResponse(AnomalyRule rule, boolean enabled, Map<String, String> parameters) {

    static List<AnomalyRuleResponse> from(AnomalyDetectionProperties properties) {
        AnomalyDetectionConfig config = properties.toConfig();
        return List.of(
                new AnomalyRuleResponse(AnomalyRule.THRESHOLD_VIOLATION, config.isEnabled(AnomalyRule.THRESHOLD_VIOLATION), Map.of("thresholds", "Uses each sensor's configured warning and critical thresholds")),
                new AnomalyRuleResponse(AnomalyRule.SPIKE, config.isEnabled(AnomalyRule.SPIKE), Map.of("absoluteDelta", Double.toString(config.spikeAbsoluteDelta()), "relativeDelta", Double.toString(config.spikeRelativeDelta()))),
                new AnomalyRuleResponse(AnomalyRule.SUSTAINED_VIOLATION, config.isEnabled(AnomalyRule.SUSTAINED_VIOLATION), Map.of("readings", Integer.toString(config.sustainedReadings()))),
                new AnomalyRuleResponse(AnomalyRule.MISSING_HEARTBEAT, config.isEnabled(AnomalyRule.MISSING_HEARTBEAT), Map.of("timeoutSeconds", Long.toString(config.heartbeatTimeout().toSeconds()))),
                new AnomalyRuleResponse(AnomalyRule.STALE_TELEMETRY, config.isEnabled(AnomalyRule.STALE_TELEMETRY), Map.of("timeoutMinutes", Long.toString(config.staleTelemetryAfter().toMinutes()))),
                new AnomalyRuleResponse(AnomalyRule.SENSOR_MALFUNCTION, config.isEnabled(AnomalyRule.SENSOR_MALFUNCTION), Map.of("range", "Uses each sensor's configured minimum and maximum")),
                new AnomalyRuleResponse(AnomalyRule.BATTERY_DEPLETION, config.isEnabled(AnomalyRule.BATTERY_DEPLETION), Map.of("criticalPercent", Double.toString(config.batteryCriticalPercent())))
        );
    }
}
