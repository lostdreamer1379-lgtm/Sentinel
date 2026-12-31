package com.sentinel.core.anomaly;

import com.sentinel.core.device.Device;
import com.sentinel.core.device.DeviceId;
import com.sentinel.core.device.DeviceRepository;
import com.sentinel.core.device.DeviceType;
import com.sentinel.core.incident.Incident;
import com.sentinel.core.incident.IncidentId;
import com.sentinel.core.incident.IncidentManagementService;
import com.sentinel.core.incident.IncidentQuery;
import com.sentinel.core.incident.IncidentRepository;
import com.sentinel.core.incident.IncidentSeverity;
import com.sentinel.core.sensor.MetricType;
import com.sentinel.core.sensor.Sensor;
import com.sentinel.core.sensor.SensorDataType;
import com.sentinel.core.sensor.SensorId;
import com.sentinel.core.telemetry.TelemetryAggregate;
import com.sentinel.core.telemetry.TelemetryEvent;
import com.sentinel.core.telemetry.TelemetryEventId;
import com.sentinel.core.telemetry.TelemetryPage;
import com.sentinel.core.telemetry.TelemetryQuery;
import com.sentinel.core.telemetry.TelemetryRepository;
import com.sentinel.core.telemetry.TelemetrySource;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class AnomalyDetectionServiceTest {

    private final Instant now = Instant.now();
    private FakeDeviceRepository devices;
    private FakeTelemetryRepository telemetry;
    private FakeAnomalyRepository anomalies;
    private FakeIncidentRepository incidents;
    private AnomalyDetectionService service;
    private Device device;
    private Sensor sensor;

    @BeforeEach
    void setUp() {
        devices = new FakeDeviceRepository();
        telemetry = new FakeTelemetryRepository();
        anomalies = new FakeAnomalyRepository();
        incidents = new FakeIncidentRepository();
        IncidentManagementService incidentService = new IncidentManagementService(incidents);
        service = new AnomalyDetectionService(devices, telemetry, anomalies, incidentService,
                AnomalyDetectionConfig.defaults());

        device = Device.register("Lab gateway", null, DeviceType.GATEWAY, null, Set.of());
        sensor = Sensor.register(device.id(), "Temperature", MetricType.TEMPERATURE, "C",
                SensorDataType.NUMERIC, 0.0, 100.0, 35.0, 45.0);
        device.addSensor(sensor);
        devices.save(device);
    }

    @Test
    void rulesAreEnabledByDefaultAndCanBeToggledAtRuntime() {
        assertThat(service.enabledRules()).containsExactlyInAnyOrder(AnomalyRule.values());

        service.setRuleEnabled(AnomalyRule.THRESHOLD_VIOLATION, false);
        TelemetryEvent first = event(50.0, now, 1L);
        service.onAccepted(device, sensor, first, Optional.empty());

        assertThat(anomalies.findAll(new AnomalyQuery(device.id(), null, true)))
                .noneMatch(anomaly -> anomaly.rule() == AnomalyRule.THRESHOLD_VIOLATION);

        service.setRuleEnabled(AnomalyRule.THRESHOLD_VIOLATION, true);
        service.onAccepted(device, sensor, event(50.0, now.plusSeconds(1), 2L), Optional.of(first));

        assertThat(anomalies.findAll(new AnomalyQuery(device.id(), null, true)))
                .anyMatch(anomaly -> anomaly.rule() == AnomalyRule.THRESHOLD_VIOLATION);
    }

    @Test
    void repeatedThresholdReadingsUpdateOneAnomalyAndOneIncidentThenResolve() {
        TelemetryEvent first = event(36.0, now, 1L);
        service.onAccepted(device, sensor, first, Optional.empty());

        TelemetryEvent second = event(50.0, now.plusSeconds(1), 2L);
        service.onAccepted(device, sensor, second, Optional.of(first));

        Anomaly active = anomalies.findAll(new AnomalyQuery(device.id(), null, true)).stream()
                .filter(anomaly -> anomaly.rule() == AnomalyRule.THRESHOLD_VIOLATION)
                .findFirst().orElseThrow();
        assertThat(active.occurrenceCount()).isEqualTo(2);
        assertThat(active.eventIds()).containsExactly(first.id(), second.id());
        assertThat(active.severity()).isEqualTo(AnomalySeverity.CRITICAL);
        assertThat(incidents.findAll(new IncidentQuery(device.id(), null, null))).hasSize(1);
        assertThat(incidents.findAll(new IncidentQuery(device.id(), null, null)).getFirst().severity())
                .isEqualTo(IncidentSeverity.CRITICAL);

        service.onAccepted(device, sensor, event(30.0, now.plusSeconds(2), 3L), Optional.of(second));

        assertThat(anomalies.findActiveByCorrelationKey(active.correlationKey())).isEmpty();
        assertThat(anomalies.findAll(new AnomalyQuery(device.id(), null, false))).hasSize(1);
    }

    @Test
    void staleTelemetryCreatesOneCorrelatedDeviceIncident() {
        device.recordHeartbeat(now.minus(Duration.ofHours(1)));
        devices.save(device);
        TelemetryEvent oldEvent = event(20.0, now.minus(Duration.ofHours(1)), 1L);
        telemetry.save(oldEvent);

        service.sweep(now);
        service.sweep(now.plusSeconds(30));

        List<Anomaly> stale = anomalies.findAll(new AnomalyQuery(device.id(), null, true)).stream()
                .filter(anomaly -> anomaly.rule() == AnomalyRule.STALE_TELEMETRY)
                .toList();
        assertThat(stale).hasSize(1);
        assertThat(stale.get(0).occurrenceCount()).isEqualTo(1);
        assertThat(incidents.findAll(new IncidentQuery(device.id(), null, null))).hasSize(1);
    }

    @Test
    void disablingSensorMalfunctionRuleResolvesPreviouslyPersistedDetection() {
        TelemetryEvent oldEvent = event(120.0, now.minusSeconds(1), 1L);
        String key = Anomaly.correlationKey(device.id(), sensor.id(), AnomalyRule.SENSOR_MALFUNCTION);
        Anomaly oldAnomaly = Anomaly.open(key, device.id(), sensor.id(), AnomalyRule.SENSOR_MALFUNCTION,
                AnomalySeverity.CRITICAL, oldEvent.value(), "[0.0, 100.0]", oldEvent.receivedAt(),
                "Out of range", oldEvent.id());
        anomalies.save(oldAnomaly);

        AnomalyDetectionConfig configWithoutMalfunction = new AnomalyDetectionConfig(
                Set.of(AnomalyRule.THRESHOLD_VIOLATION, AnomalyRule.SPIKE, AnomalyRule.SUSTAINED_VIOLATION,
                        AnomalyRule.MISSING_HEARTBEAT, AnomalyRule.STALE_TELEMETRY, AnomalyRule.BATTERY_DEPLETION),
                10.0, 0.5, 3, Duration.ofMinutes(30), Duration.ofMinutes(2), 10.0);
        service = new AnomalyDetectionService(devices, telemetry, anomalies,
                new IncidentManagementService(incidents), configWithoutMalfunction);

        service.onAccepted(device, sensor, event(120.0, now, 2L), Optional.empty());

        assertThat(anomalies.findActiveByCorrelationKey(key)).isEmpty();
    }

    private TelemetryEvent event(double value, Instant at, long sequence) {
        return TelemetryEvent.reconstruct(TelemetryEventId.generate(), device.id(), sensor.id(), value, "C",
                at, at, sequence, TelemetrySource.SIMULATOR);
    }

    private static final class FakeDeviceRepository implements DeviceRepository {
        private final Map<DeviceId, Device> store = new LinkedHashMap<>();
        @Override public Device save(Device device) { store.put(device.id(), device); return device; }
        @Override public Optional<Device> findById(DeviceId id) { return Optional.ofNullable(store.get(id)); }
        @Override public List<Device> findAll() { return new ArrayList<>(store.values()); }
        @Override public List<Device> findAllActive() {
            return store.values().stream().filter(device -> device.status().isOperationallyActive()).toList();
        }
        @Override public boolean existsByNameIgnoreCase(String name) { return false; }
        @Override public void deleteById(DeviceId id) { store.remove(id); }
    }

    private static final class FakeTelemetryRepository implements TelemetryRepository {
        private final List<TelemetryEvent> events = new ArrayList<>();
        @Override public TelemetryEvent save(TelemetryEvent event) { events.add(event); return event; }
        @Override public TelemetryPage query(TelemetryQuery query) {
            return new TelemetryPage(List.of(), 0, query.page(), query.pageSize());
        }
        @Override public Optional<TelemetryEvent> findLatestForSensor(SensorId sensorId) {
            return events.stream().filter(event -> event.sensorId().equals(sensorId))
                    .max(Comparator.comparing(TelemetryEvent::eventTimestamp));
        }
        @Override public boolean existsDuplicate(TelemetryEvent candidate) { return false; }
        @Override public TelemetryAggregate aggregate(SensorId sensorId, Instant start, Instant end) {
            return TelemetryAggregate.empty(sensorId, start, end);
        }
    }

    private static final class FakeAnomalyRepository implements AnomalyRepository {
        private final Map<AnomalyId, Anomaly> store = new LinkedHashMap<>();
        @Override public Anomaly save(Anomaly anomaly) { store.put(anomaly.id(), anomaly); return anomaly; }
        @Override public Optional<Anomaly> findById(AnomalyId id) { return Optional.ofNullable(store.get(id)); }
        @Override public Optional<Anomaly> findActiveByCorrelationKey(String key) {
            return store.values().stream().filter(Anomaly::active)
                    .filter(anomaly -> anomaly.correlationKey().equals(key)).findFirst();
        }
        @Override public List<Anomaly> findAll(AnomalyQuery query) {
            return store.values().stream()
                    .filter(anomaly -> query.deviceId() == null || anomaly.deviceId().equals(query.deviceId()))
                    .filter(anomaly -> query.severity() == null || anomaly.severity() == query.severity())
                    .filter(anomaly -> query.active() == null || anomaly.active() == query.active())
                    .toList();
        }
        @Override public List<Anomaly> findActiveByDevice(DeviceId deviceId) {
            return findAll(new AnomalyQuery(deviceId, null, true));
        }
    }

    private static final class FakeIncidentRepository implements IncidentRepository {
        private final Map<String, Incident> store = new LinkedHashMap<>();
        @Override public Incident save(Incident incident) { store.put(incident.correlationKey(), incident); return incident; }
        @Override public Optional<Incident> findById(IncidentId id) {
            return store.values().stream().filter(incident -> incident.id().equals(id)).findFirst();
        }
        @Override public Optional<Incident> findByCorrelationKey(String key) { return Optional.ofNullable(store.get(key)); }
        @Override public List<Incident> findAll(IncidentQuery query) {
            return store.values().stream()
                    .filter(incident -> query.deviceId() == null || incident.deviceId().equals(query.deviceId()))
                    .filter(incident -> query.severity() == null || incident.severity() == query.severity())
                    .filter(incident -> query.status() == null || incident.status() == query.status())
                    .toList();
        }
        @Override public long countActiveCriticalByDevice(DeviceId deviceId) {
            return store.values().stream()
                    .filter(incident -> incident.deviceId().equals(deviceId))
                    .filter(incident -> incident.severity() == IncidentSeverity.CRITICAL)
                    .filter(incident -> incident.status().isActive()).count();
        }

        @Override public void deleteAll() {
            store.clear();
        }
    }
}
