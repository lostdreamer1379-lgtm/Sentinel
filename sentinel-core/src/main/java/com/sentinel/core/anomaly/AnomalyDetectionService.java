package com.sentinel.core.anomaly;

import com.sentinel.core.device.Device;
import com.sentinel.core.device.DeviceRepository;
import com.sentinel.core.device.DeviceStatus;
import com.sentinel.core.incident.IncidentManagementService;
import com.sentinel.core.sensor.MetricType;
import com.sentinel.core.sensor.Sensor;
import com.sentinel.core.sensor.SensorId;
import com.sentinel.core.telemetry.TelemetryEvent;
import com.sentinel.core.telemetry.TelemetryEventObserver;
import com.sentinel.core.telemetry.TelemetryRepository;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Evaluates deterministic, explainable rules after accepted telemetry and
 * during scheduled freshness sweeps. It correlates each active condition
 * by device, sensor and rule, then feeds the resulting anomaly to incident
 * management.
 */
public final class AnomalyDetectionService implements TelemetryEventObserver {

    private final DeviceRepository deviceRepository;
    private final TelemetryRepository telemetryRepository;
    private final AnomalyRepository anomalyRepository;
    private final AnomalyIncidentDispatcher incidentDispatcher;
    private final AnomalyDetectionConfig config;
    private final AtomicReference<Set<AnomalyRule>> enabledRules;

    public AnomalyDetectionService(DeviceRepository deviceRepository, TelemetryRepository telemetryRepository,
                                   AnomalyRepository anomalyRepository,
                                   IncidentManagementService incidentManagementService,
                                   AnomalyDetectionConfig config) {
        this(deviceRepository, telemetryRepository, anomalyRepository, incidentManagementService, config,
                incidentManagementService::recordAnomaly);
    }

    public AnomalyDetectionService(DeviceRepository deviceRepository, TelemetryRepository telemetryRepository,
                                   AnomalyRepository anomalyRepository,
                                   IncidentManagementService incidentManagementService,
                                   AnomalyDetectionConfig config,
                                   AnomalyIncidentDispatcher incidentDispatcher) {
        this.deviceRepository = Objects.requireNonNull(deviceRepository, "deviceRepository must not be null");
        this.telemetryRepository = Objects.requireNonNull(telemetryRepository, "telemetryRepository must not be null");
        this.anomalyRepository = Objects.requireNonNull(anomalyRepository, "anomalyRepository must not be null");
        Objects.requireNonNull(incidentManagementService,
                "incidentManagementService must not be null");
        this.incidentDispatcher = Objects.requireNonNull(incidentDispatcher, "incidentDispatcher must not be null");
        this.config = Objects.requireNonNull(config, "config must not be null");
        this.enabledRules = new AtomicReference<>(config.enabledRules());
    }

    public Set<AnomalyRule> enabledRules() {
        return enabledRules.get();
    }

    public void setRuleEnabled(AnomalyRule rule, boolean enabled) {
        Objects.requireNonNull(rule, "rule must not be null");
        enabledRules.updateAndGet(current -> {
            Set<AnomalyRule> updated = EnumSet.noneOf(AnomalyRule.class);
            updated.addAll(current);
            if (enabled) {
                updated.add(rule);
            } else {
                updated.remove(rule);
            }
            return Set.copyOf(updated);
        });
    }

    @Override
    public void onAccepted(Device device, Sensor sensor, TelemetryEvent event,
                           Optional<TelemetryEvent> previousEvent) {
        Instant detectedAt = event.receivedAt();
        Set<AnomalyRule> activeRules = enabledRules.get();
        List<Candidate> candidates = new ArrayList<>();

        Optional<Sensor.ThresholdViolation> thresholdViolation = activeRules.contains(AnomalyRule.THRESHOLD_VIOLATION)
                ? sensor.evaluate(event.value()) : Optional.empty();
        thresholdViolation.ifPresent(violation -> {
            AnomalySeverity severity = violation.level() == Sensor.ThresholdViolation.Level.CRITICAL
                    ? AnomalySeverity.CRITICAL : AnomalySeverity.WARNING;
            candidates.add(new Candidate(AnomalyRule.THRESHOLD_VIOLATION, severity, event.value(),
                    "threshold " + violation.threshold(),
                    sensor.name() + " reading " + event.value() + " " + nullToEmpty(sensor.unit())
                            + " crossed its " + violation.level().name().toLowerCase() + " threshold "
                            + violation.threshold()));

            if (activeRules.contains(AnomalyRule.SUSTAINED_VIOLATION)) {
                String key = Anomaly.correlationKey(device.id(), sensor.id(), AnomalyRule.THRESHOLD_VIOLATION);
                long priorCount = anomalyRepository.findActiveByCorrelationKey(key)
                        .map(Anomaly::occurrenceCount).orElse(0L);
                if (priorCount + 1 >= config.sustainedReadings()) {
                    candidates.add(new Candidate(AnomalyRule.SUSTAINED_VIOLATION, severity, event.value(),
                            "at least " + config.sustainedReadings() + " consecutive threshold violations",
                            sensor.name() + " has remained beyond its configured threshold for "
                                    + config.sustainedReadings() + " or more readings"));
                }
            }
        });

        boolean malfunction = activeRules.contains(AnomalyRule.SENSOR_MALFUNCTION)
                && isOutsideConfiguredRange(sensor, event.value());
        if (malfunction) {
            candidates.add(new Candidate(AnomalyRule.SENSOR_MALFUNCTION, AnomalySeverity.CRITICAL, event.value(),
                    formatRange(sensor), sensor.name() + " reported " + event.value()
                            + ", outside its configured sensor range " + formatRange(sensor)));
        }

        if (sensor.metricType() == MetricType.BATTERY_PERCENTAGE
                && activeRules.contains(AnomalyRule.BATTERY_DEPLETION)
                && event.value() <= config.batteryCriticalPercent()) {
            candidates.add(new Candidate(AnomalyRule.BATTERY_DEPLETION, AnomalySeverity.CRITICAL, event.value(),
                    ">" + config.batteryCriticalPercent() + "%",
                    "Battery level is " + event.value() + "%, at or below the critical "
                            + config.batteryCriticalPercent() + "% threshold"));
        }

        previousEvent.ifPresent(previous -> {
            double change = Math.abs(event.value() - previous.value());
            double relativeLimit = Math.abs(previous.value()) * config.spikeRelativeDelta();
            if (activeRules.contains(AnomalyRule.SPIKE)
                    && change >= Math.max(config.spikeAbsoluteDelta(), relativeLimit)) {
                candidates.add(new Candidate(AnomalyRule.SPIKE, AnomalySeverity.WARNING, event.value(),
                        "change < " + Math.max(config.spikeAbsoluteDelta(), relativeLimit),
                        sensor.name() + " changed by " + change + " " + nullToEmpty(sensor.unit())
                                + " from the preceding reading"));
            }
        });

        for (AnomalyRule rule : List.of(AnomalyRule.THRESHOLD_VIOLATION, AnomalyRule.SUSTAINED_VIOLATION,
                AnomalyRule.SENSOR_MALFUNCTION, AnomalyRule.BATTERY_DEPLETION, AnomalyRule.SPIKE)) {
            if (candidates.stream().noneMatch(candidate -> candidate.rule() == rule)) {
                resolve(device.id(), sensor.id(), rule, detectedAt);
            }
        }

        for (Candidate candidate : candidates) {
            if (activeRules.contains(candidate.rule())) {
                record(device, sensor, candidate, detectedAt, event);
            }
        }

        resolve(device.id(), null, AnomalyRule.MISSING_HEARTBEAT, detectedAt);
    }

    /**
     * Finds long-silent devices and sensors. It only opens stale telemetry
     * after a sensor has produced at least one reading; never-seen sensors
     * are onboarding state, not stale-data incidents.
     */
    public int sweep(Instant now) {
        int detected = 0;
        Set<AnomalyRule> activeRules = enabledRules.get();
        for (Device device : deviceRepository.findAllActive()) {
            Optional<Instant> lastSeen = device.lastSeenAt();
            boolean missedHeartbeat = (device.status() == DeviceStatus.OFFLINE
                    || device.status() == DeviceStatus.PENDING)
                    && Duration.between(lastSeen.orElse(device.createdAt()), now)
                    .compareTo(config.heartbeatTimeout()) >= 0;
            if (activeRules.contains(AnomalyRule.MISSING_HEARTBEAT) && missedHeartbeat) {
                Candidate candidate = new Candidate(AnomalyRule.MISSING_HEARTBEAT, AnomalySeverity.CRITICAL,
                        null, "heartbeat within " + config.heartbeatTimeout(),
                        "Device has not sent a heartbeat within " + config.heartbeatTimeout().toMinutes() + " minutes");
                record(device, null, candidate, now, null);
                detected++;
            } else {
                resolve(device.id(), null, AnomalyRule.MISSING_HEARTBEAT, now);
            }

            for (Sensor sensor : device.sensors()) {
                Optional<TelemetryEvent> latest = telemetryRepository.findLatestForSensor(sensor.id());
                boolean stale = latest.map(event ->
                                Duration.between(event.eventTimestamp(), now).compareTo(config.staleTelemetryAfter()) >= 0)
                        .orElse(false);
                if (activeRules.contains(AnomalyRule.STALE_TELEMETRY) && stale) {
                    TelemetryEvent event = latest.orElseThrow();
                    Candidate candidate = new Candidate(AnomalyRule.STALE_TELEMETRY, AnomalySeverity.WARNING,
                            event.value(), "telemetry newer than " + config.staleTelemetryAfter(),
                            "No telemetry has been received from " + sensor.name() + " for "
                                    + config.staleTelemetryAfter().toMinutes() + " minutes");
                    record(device, sensor, candidate, now, event);
                    detected++;
                } else {
                    resolve(device.id(), sensor.id(), AnomalyRule.STALE_TELEMETRY, now);
                }
            }
        }
        return detected;
    }

    private void record(Device device, Sensor sensor, Candidate candidate, Instant detectedAt, TelemetryEvent event) {
        SensorId sensorId = sensor == null ? null : sensor.id();
        String key = Anomaly.correlationKey(device.id(), sensorId, candidate.rule());
        Anomaly anomaly = anomalyRepository.findActiveByCorrelationKey(key)
                .map(existing -> existing.recordOccurrence(candidate.severity(), candidate.observedValue(),
                        detectedAt, candidate.explanation(), event == null ? null : event.id()))
                .orElseGet(() -> Anomaly.open(key, device.id(), sensorId, candidate.rule(), candidate.severity(),
                        candidate.observedValue(), candidate.expectedRange(), detectedAt, candidate.explanation(),
                        event == null ? null : event.id()));
        anomaly = anomalyRepository.save(anomaly);
        incidentDispatcher.dispatch(anomaly, detectedAt);
    }

    private void resolve(com.sentinel.core.device.DeviceId deviceId, SensorId sensorId,
                         AnomalyRule rule, Instant at) {
        String key = Anomaly.correlationKey(deviceId, sensorId, rule);
        anomalyRepository.findActiveByCorrelationKey(key)
                .ifPresent(anomaly -> anomalyRepository.save(anomaly.resolve(at)));
    }

    private boolean isOutsideConfiguredRange(Sensor sensor, double value) {
        return (sensor.minimumValue() != null && value < sensor.minimumValue())
                || (sensor.maximumValue() != null && value > sensor.maximumValue());
    }

    private String formatRange(Sensor sensor) {
        return "[" + (sensor.minimumValue() == null ? "-infinity" : sensor.minimumValue())
                + ", " + (sensor.maximumValue() == null ? "+infinity" : sensor.maximumValue()) + "]";
    }

    private String nullToEmpty(String value) {
        return value == null ? "" : value;
    }

    private record Candidate(AnomalyRule rule, AnomalySeverity severity, Double observedValue,
                             String expectedRange, String explanation) {
    }
}
