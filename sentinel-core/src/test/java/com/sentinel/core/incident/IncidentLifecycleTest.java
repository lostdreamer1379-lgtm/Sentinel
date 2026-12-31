package com.sentinel.core.incident;

import com.sentinel.core.anomaly.Anomaly;
import com.sentinel.core.anomaly.AnomalyId;
import com.sentinel.core.anomaly.AnomalyRule;
import com.sentinel.core.anomaly.AnomalySeverity;
import com.sentinel.core.device.DeviceId;
import com.sentinel.core.exception.IllegalStateTransitionException;
import com.sentinel.core.exception.InvalidDomainStateException;
import com.sentinel.core.sensor.SensorId;
import com.sentinel.core.telemetry.TelemetryEventId;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class IncidentLifecycleTest {

    @Test
    void correlatesRepeatedAnomaliesAndRetainsHistory() {
        InMemoryIncidentRepository repository = new InMemoryIncidentRepository();
        IncidentManagementService service = new IncidentManagementService(repository);
        DeviceId deviceId = DeviceId.generate();
        SensorId sensorId = SensorId.generate();
        Instant now = Instant.now();
        Anomaly first = anomaly(deviceId, sensorId, now, TelemetryEventId.generate(), AnomalySeverity.WARNING);

        Incident created = service.recordAnomaly(first, now);
        Incident updated = service.recordAnomaly(
                anomaly(deviceId, sensorId, now.plusSeconds(1), TelemetryEventId.generate(), AnomalySeverity.CRITICAL),
                now.plusSeconds(1));

        assertThat(updated.id()).isEqualTo(created.id());
        assertThat(updated.anomalyIds()).hasSize(2);
        assertThat(updated.eventIds()).hasSize(2);
        assertThat(updated.severity()).isEqualTo(IncidentSeverity.CRITICAL);

        Incident acknowledged = service.acknowledge(created.id(), "operator", now.plusSeconds(2));
        assertThat(acknowledged.status()).isEqualTo(IncidentStatus.ACKNOWLEDGED);
        Incident investigating = service.investigate(created.id(), "operator", now.plusSeconds(3));
        assertThat(investigating.status()).isEqualTo(IncidentStatus.INVESTIGATING);
        Incident commented = service.addComment(created.id(), "operator", "Checking the sensor", now.plusSeconds(4));
        assertThat(commented.comments()).hasSize(1);
        Incident assigned = service.assign(created.id(), "operator", "on-call", now.plusSeconds(5));
        assertThat(assigned.assignee()).isEqualTo("on-call");
        Incident resolved = service.resolve(created.id(), "operator", "Signal returned to normal", now.plusSeconds(6));

        assertThat(resolved.status()).isEqualTo(IncidentStatus.RESOLVED);
        assertThat(resolved.history()).extracting(Incident.HistoryEntry::action)
                .contains("CREATED", "ACKNOWLEDGED", "INVESTIGATING", "COMMENTED", "ASSIGNED", "RESOLVED");

        Incident reopened = service.reopen(created.id(), "operator", "Condition recurred", now.plusSeconds(7));
        assertThat(reopened.status()).isEqualTo(IncidentStatus.REOPENED);
        assertThat(reopened.resolvedAt()).isNull();
    }

    @Test
    void rejectsInvalidLifecycleTransitionsAndBlankComments() {
        Instant now = Instant.now();
        Incident incident = Incident.open(
                anomaly(DeviceId.generate(), SensorId.generate(), now, null, AnomalySeverity.WARNING),
                "Threshold exceeded", now);

        assertThatThrownBy(() -> incident.reopen("operator", null, now))
                .isInstanceOf(IllegalStateTransitionException.class);
        assertThatThrownBy(() -> incident.addComment("operator", "   ", now))
                .isInstanceOf(InvalidDomainStateException.class);
    }

    private Anomaly anomaly(DeviceId deviceId, SensorId sensorId, Instant at,
                            TelemetryEventId eventId, AnomalySeverity severity) {
        return Anomaly.open(Anomaly.correlationKey(deviceId, sensorId, AnomalyRule.THRESHOLD_VIOLATION),
                deviceId, sensorId, AnomalyRule.THRESHOLD_VIOLATION, severity, 42.0,
                "below 40", at, "Value exceeded its configured threshold",
                eventId);
    }

    private static final class InMemoryIncidentRepository implements IncidentRepository {
        private final Map<String, Incident> byCorrelationKey = new LinkedHashMap<>();

        @Override public Incident save(Incident incident) {
            byCorrelationKey.put(incident.correlationKey(), incident);
            return incident;
        }

        @Override public Optional<Incident> findById(IncidentId id) {
            return byCorrelationKey.values().stream().filter(incident -> incident.id().equals(id)).findFirst();
        }

        @Override public Optional<Incident> findByCorrelationKey(String key) {
            return Optional.ofNullable(byCorrelationKey.get(key));
        }

        @Override public List<Incident> findAll(IncidentQuery query) {
            return new ArrayList<>(byCorrelationKey.values());
        }

        @Override public long countActiveCriticalByDevice(DeviceId deviceId) {
            return byCorrelationKey.values().stream()
                    .filter(incident -> incident.deviceId().equals(deviceId))
                    .filter(incident -> incident.severity() == IncidentSeverity.CRITICAL)
                    .filter(incident -> incident.status().isActive())
                    .count();
        }

        @Override public void deleteAll() {
            byCorrelationKey.clear();
        }
    }
}
