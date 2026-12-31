package com.sentinel.core.health;

import com.sentinel.core.device.Device;
import com.sentinel.core.device.DeviceId;
import com.sentinel.core.device.DeviceRepository;
import com.sentinel.core.device.DeviceType;
import com.sentinel.core.anomaly.Anomaly;
import com.sentinel.core.anomaly.AnomalyId;
import com.sentinel.core.anomaly.AnomalyQuery;
import com.sentinel.core.anomaly.AnomalyRepository;
import com.sentinel.core.anomaly.AnomalyRule;
import com.sentinel.core.anomaly.AnomalySeverity;
import com.sentinel.core.incident.Incident;
import com.sentinel.core.incident.IncidentId;
import com.sentinel.core.incident.IncidentQuery;
import com.sentinel.core.incident.IncidentRepository;
import com.sentinel.core.exception.EntityNotFoundException;
import com.sentinel.core.sensor.MetricType;
import com.sentinel.core.sensor.Sensor;
import com.sentinel.core.sensor.SensorDataType;
import com.sentinel.core.sensor.SensorId;
import com.sentinel.core.telemetry.TelemetryAggregate;
import com.sentinel.core.telemetry.TelemetryEvent;
import com.sentinel.core.telemetry.TelemetryPage;
import com.sentinel.core.telemetry.TelemetryQuery;
import com.sentinel.core.telemetry.TelemetryRepository;
import com.sentinel.core.telemetry.TelemetrySource;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DisplayName("DeviceMonitoringService")
class DeviceMonitoringServiceTest {

    private FakeDeviceRepository deviceRepository;
    private FakeTelemetryRepository telemetryRepository;
    private DeviceMonitoringService service;
    private final Instant now = Instant.now();

    @BeforeEach
    void setUp() {
        deviceRepository = new FakeDeviceRepository();
        telemetryRepository = new FakeTelemetryRepository();
        service = new DeviceMonitoringService(deviceRepository, telemetryRepository, new DeviceHealthCalculator(),
                new EmptyAnomalyRepository(), new EmptyIncidentRepository());
    }

    @Test
    @DisplayName("getDeviceHealth throws for an unknown device")
    void throwsForUnknownDevice() {
        assertThatThrownBy(() -> service.getDeviceHealth(DeviceId.generate(), now))
                .isInstanceOf(EntityNotFoundException.class);
    }

    @Test
    @DisplayName("getDeviceHealth assembles the latest telemetry per sensor for the calculator")
    void assemblesLatestTelemetryPerSensor() {
        Device device = Device.register("Gateway 1", null, DeviceType.GATEWAY, null, Set.of());
        Sensor sensor = Sensor.register(device.id(), "Temperature", MetricType.TEMPERATURE, "°C", SensorDataType.NUMERIC, null, null, null, null);
        device.addSensor(sensor);
        device.recordHeartbeat(now);
        deviceRepository.save(device);
        telemetryRepository.save(TelemetryEvent.record(device.id(), sensor.id(), 22.0, "°C", now, null, TelemetrySource.SIMULATOR));

        DeviceHealth health = service.getDeviceHealth(device.id(), now);

        assertThat(health.score()).isEqualTo(100);
    }

    @Test
    @DisplayName("getFleetHealth returns health for every active device and excludes archived ones")
    void fleetHealthExcludesArchived() {
        Device active = Device.register("Gateway 1", null, DeviceType.GATEWAY, null, Set.of());
        Device archived = Device.register("Gateway 2", null, DeviceType.GATEWAY, null, Set.of());
        archived.archive();
        deviceRepository.save(active);
        deviceRepository.save(archived);

        List<DeviceHealth> fleetHealth = service.getFleetHealth(now);

        assertThat(fleetHealth).extracting(DeviceHealth::deviceId).containsExactly(active.id());
    }

    private static final class FakeDeviceRepository implements DeviceRepository {
        private final Map<DeviceId, Device> store = new LinkedHashMap<>();

        @Override
        public Device save(Device device) {
            store.put(device.id(), device);
            return device;
        }

        @Override
        public Optional<Device> findById(DeviceId id) {
            return Optional.ofNullable(store.get(id));
        }

        @Override
        public List<Device> findAll() {
            return new ArrayList<>(store.values());
        }

        @Override
        public List<Device> findAllActive() {
            return store.values().stream().filter(d -> d.status().isOperationallyActive()).toList();
        }

        @Override
        public boolean existsByNameIgnoreCase(String name) {
            return store.values().stream().anyMatch(d -> d.name().equalsIgnoreCase(name));
        }

        @Override
        public void deleteById(DeviceId id) {
            store.remove(id);
        }
    }

    /**
     * Minimal telemetry repository fake scoped to this test class
     * (distinct from the one in the telemetry package's own tests, which
     * is package-private there and therefore not reusable here — each
     * package maintains its own small fakes rather than widening another
     * package's test-only visibility).
     */
    private static final class FakeTelemetryRepository implements TelemetryRepository {
        private final List<TelemetryEvent> events = new ArrayList<>();

        @Override
        public TelemetryEvent save(TelemetryEvent event) {
            events.add(event);
            return event;
        }

        @Override
        public TelemetryPage query(TelemetryQuery query) {
            return new TelemetryPage(List.of(), 0, query.page(), query.pageSize());
        }

        @Override
        public Optional<TelemetryEvent> findLatestForSensor(SensorId sensorId) {
            return events.stream().filter(e -> e.sensorId().equals(sensorId)).max(Comparator.comparing(TelemetryEvent::eventTimestamp));
        }

        @Override
        public boolean existsDuplicate(TelemetryEvent candidate) {
            return false;
        }

        @Override
        public TelemetryAggregate aggregate(SensorId sensorId, Instant windowStart, Instant windowEnd) {
            return TelemetryAggregate.empty(sensorId, windowStart, windowEnd);
        }
    }

    private static final class EmptyAnomalyRepository implements AnomalyRepository {
        @Override public Anomaly save(Anomaly anomaly) { return anomaly; }
        @Override public Optional<Anomaly> findById(AnomalyId id) { return Optional.empty(); }
        @Override public Optional<Anomaly> findActiveByCorrelationKey(String correlationKey) { return Optional.empty(); }
        @Override public List<Anomaly> findAll(AnomalyQuery query) { return List.of(); }
        @Override public List<Anomaly> findActiveByDevice(DeviceId deviceId) { return List.of(); }
    }

    private static final class EmptyIncidentRepository implements IncidentRepository {
        @Override public Incident save(Incident incident) { return incident; }
        @Override public Optional<Incident> findById(IncidentId id) { return Optional.empty(); }
        @Override public Optional<Incident> findByCorrelationKey(String correlationKey) { return Optional.empty(); }
        @Override public List<Incident> findAll(IncidentQuery query) { return List.of(); }
        @Override public long countActiveCriticalByDevice(DeviceId deviceId) { return 0; }
        @Override public void deleteAll() { }
    }
}
