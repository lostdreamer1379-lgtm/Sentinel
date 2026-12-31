package com.sentinel.core.telemetry;

import com.sentinel.core.device.Device;
import com.sentinel.core.device.DeviceId;
import com.sentinel.core.device.DeviceRepository;
import com.sentinel.core.device.DeviceStatus;
import com.sentinel.core.device.DeviceType;
import com.sentinel.core.sensor.MetricType;
import com.sentinel.core.sensor.Sensor;
import com.sentinel.core.sensor.SensorDataType;
import com.sentinel.core.sensor.SensorId;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("TelemetryProcessingService")
class TelemetryProcessingServiceTest {

    private DeviceRepository deviceRepository;
    private TelemetryRepository telemetryRepository;
    private TelemetryProcessingService service;
    private Device device;
    private Sensor sensor;

    @BeforeEach
    void setUp() {
        deviceRepository = new FakeDeviceRepository();
        telemetryRepository = new InMemoryTelemetryRepository();
        service = new TelemetryProcessingService(deviceRepository, telemetryRepository);

        device = Device.register("Gateway 1", null, DeviceType.GATEWAY, null, Set.of());
        sensor = Sensor.register(device.id(), "Temperature", MetricType.TEMPERATURE, "°C", SensorDataType.NUMERIC,
                -20.0, 80.0, 35.0, 45.0);
        device.addSensor(sensor);
        deviceRepository.save(device);
    }

    @Nested
    @DisplayName("device/sensor verification")
    class Verification {

        @Test
        @DisplayName("returns UnknownDevice for a device that does not exist")
        void unknownDevice() {
            var result = service.process(DeviceId.generate(), sensor.id(), 20.0, Instant.now(), null, TelemetrySource.SIMULATOR);

            assertThat(result).isInstanceOf(TelemetryProcessingResult.UnknownDevice.class);
        }

        @Test
        @DisplayName("returns UnknownDevice for an archived device")
        void archivedDeviceIsUnknown() {
            device.archive();
            deviceRepository.save(device);

            var result = service.process(device.id(), sensor.id(), 20.0, Instant.now(), null, TelemetrySource.SIMULATOR);

            assertThat(result).isInstanceOf(TelemetryProcessingResult.UnknownDevice.class);
        }

        @Test
        @DisplayName("returns UnknownSensor for a sensor that does not exist on the device")
        void unknownSensor() {
            var result = service.process(device.id(), SensorId.generate(), 20.0, Instant.now(), null, TelemetrySource.SIMULATOR);

            assertThat(result).isInstanceOf(TelemetryProcessingResult.UnknownSensor.class);
        }

        @Test
        @DisplayName("returns UnknownSensor for a disabled sensor")
        void disabledSensorIsUnknown() {
            sensor.disable();

            var result = service.process(device.id(), sensor.id(), 20.0, Instant.now(), null, TelemetrySource.SIMULATOR);

            assertThat(result).isInstanceOf(TelemetryProcessingResult.UnknownSensor.class);
        }
    }

    @Nested
    @DisplayName("validation")
    class Validation {

        @Test
        @DisplayName("returns Rejected for a NaN value")
        void rejectsNaN() {
            var result = service.process(device.id(), sensor.id(), Double.NaN, Instant.now(), null, TelemetrySource.SIMULATOR);

            assertThat(result).isInstanceOf(TelemetryProcessingResult.Rejected.class);
        }
    }

    @Nested
    @DisplayName("acceptance and persistence")
    class Acceptance {

        @Test
        @DisplayName("accepts and persists a valid in-order reading")
        void acceptsValidReading() {
            var result = service.process(device.id(), sensor.id(), 22.0, Instant.now(), 1L, TelemetrySource.SIMULATOR);

            assertThat(result).isInstanceOf(TelemetryProcessingResult.Accepted.class);
            assertThat(telemetryRepository.findLatestForSensor(sensor.id())).isPresent();
            assertThat(device.status()).isEqualTo(DeviceStatus.ONLINE);
            assertThat(device.lastSeenAt()).isPresent();
        }

        @Test
        @DisplayName("sends accepted in-order events to the observer with the previous event")
        void notifiesObserverWithPreviousEvent() {
            List<Optional<TelemetryEvent>> previousEvents = new ArrayList<>();
            TelemetryProcessingService observingService = new TelemetryProcessingService(
                    deviceRepository, telemetryRepository,
                    (observedDevice, observedSensor, event, previous) -> previousEvents.add(previous));
            Instant start = Instant.now();

            observingService.process(device.id(), sensor.id(), 22.0, start, 1L, TelemetrySource.SIMULATOR);
            observingService.process(device.id(), sensor.id(), 23.0, start.plusSeconds(1), 2L, TelemetrySource.SIMULATOR);

            assertThat(previousEvents).hasSize(2);
            assertThat(previousEvents.get(0)).isEmpty();
            assertThat(previousEvents.get(1)).isPresent();
        }

        @Test
        @DisplayName("detects a duplicate event (same device/sensor/timestamp/sequence)")
        void detectsDuplicate() {
            Instant timestamp = Instant.now();
            service.process(device.id(), sensor.id(), 22.0, timestamp, 1L, TelemetrySource.SIMULATOR);

            var result = service.process(device.id(), sensor.id(), 22.0, timestamp, 1L, TelemetrySource.SIMULATOR);

            assertThat(result).isInstanceOf(TelemetryProcessingResult.Duplicate.class);
        }

        @Test
        @DisplayName("flags AcceptedOutOfOrder for a late-arriving reading, but still persists it")
        void flagsOutOfOrder() {
            Instant now = Instant.now();
            service.process(device.id(), sensor.id(), 22.0, now, 1L, TelemetrySource.SIMULATOR);

            Instant earlierEvent = now.minus(Duration.ofMinutes(10));
            var result = service.process(device.id(), sensor.id(), 21.0, earlierEvent, 0L, TelemetrySource.SIMULATOR);

            assertThat(result).isInstanceOf(TelemetryProcessingResult.AcceptedOutOfOrder.class);
            // Still persisted despite being out of order - out-of-order is a flag, not a rejection.
            TelemetryPage page = telemetryRepository.query(TelemetryQuery.forSensor(sensor.id(), 0, 10));
            assertThat(page.totalCount()).isEqualTo(2);
        }

        @Test
        @DisplayName("does not flag an in-order reading as out-of-order")
        void inOrderReadingNotFlagged() {
            Instant now = Instant.now();
            service.process(device.id(), sensor.id(), 22.0, now, 1L, TelemetrySource.SIMULATOR);

            var result = service.process(device.id(), sensor.id(), 23.0, now.plusSeconds(1), 2L, TelemetrySource.SIMULATOR);

            assertThat(result).isInstanceOf(TelemetryProcessingResult.Accepted.class);
        }
    }

    /**
     * Minimal device repository fake scoped to this test class (distinct
     * from the one in the device package's own tests, which is
     * package-private there and therefore not reusable here).
     */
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
}
