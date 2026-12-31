package com.sentinel.backend.anomaly;

import com.sentinel.core.anomaly.AnomalyDetectionConfig;
import com.sentinel.core.anomaly.AnomalyRule;

import java.util.List;
import java.util.Map;
import java.util.Set;

public record AnomalyRuleResponse(AnomalyRule rule, boolean enabled, Map<String, String> parameters) {

    static List<AnomalyRuleResponse> from(AnomalyDetectionProperties properties, Set<AnomalyRule> enabledRules) {
        AnomalyDetectionConfig config = properties.toConfig();
        return List.of(
                new AnomalyRuleResponse(AnomalyRule.THRESHOLD_VIOLATION, enabledRules.contains(AnomalyRule.THRESHOLD_VIOLATION), Map.of("thresholds", "Uses each sensor's configured warning and critical thresholds")),
                new AnomalyRuleResponse(AnomalyRule.SPIKE, enabledRules.contains(AnomalyRule.SPIKE), Map.of("absoluteDelta", Double.toString(config.spikeAbsoluteDelta()), "relativeDelta", Double.toString(config.spikeRelativeDelta()))),
                new AnomalyRuleResponse(AnomalyRule.SUSTAINED_VIOLATION, enabledRules.contains(AnomalyRule.SUSTAINED_VIOLATION), Map.of("readings", Integer.toString(config.sustainedReadings()))),
                new AnomalyRuleResponse(AnomalyRule.MISSING_HEARTBEAT, enabledRules.contains(AnomalyRule.MISSING_HEARTBEAT), Map.of("timeoutSeconds", Long.toString(config.heartbeatTimeout().toSeconds()))),
                new AnomalyRuleResponse(AnomalyRule.STALE_TELEMETRY, enabledRules.contains(AnomalyRule.STALE_TELEMETRY), Map.of("timeoutMinutes", Long.toString(config.staleTelemetryAfter().toMinutes()))),
                new AnomalyRuleResponse(AnomalyRule.SENSOR_MALFUNCTION, enabledRules.contains(AnomalyRule.SENSOR_MALFUNCTION), Map.of("range", "Uses each sensor's configured minimum and maximum")),
                new AnomalyRuleResponse(AnomalyRule.BATTERY_DEPLETION, enabledRules.contains(AnomalyRule.BATTERY_DEPLETION), Map.of("criticalPercent", Double.toString(config.batteryCriticalPercent())))
        );
    }
}
