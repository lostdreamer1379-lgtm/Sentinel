package com.sentinel.core.device;

import com.sentinel.core.exception.EntityNotFoundException;
import com.sentinel.core.exception.InvalidDomainStateException;
import com.sentinel.core.sensor.MetricType;
import com.sentinel.core.sensor.RegisterSensorCommand;
import com.sentinel.core.sensor.SensorDataType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DisplayName("DeviceManagementService")
class DeviceManagementServiceTest {

    private DeviceRepository repository;
    private DeviceManagementService service;

    @BeforeEach
    void setUp() {
        repository = new InMemoryDeviceRepository();
        service = new DeviceManagementService(repository);
    }

    @Nested
    @DisplayName("registerDevice")
    class RegisterDevice {

        @Test
        @DisplayName("persists a new device via the repository")
        void registersAndPersists() {
            Device device = service.registerDevice(new RegisterDeviceCommand(
                    "Weather Station Alpha", "Rooftop unit", DeviceType.ENVIRONMENTAL_STATION,
                    "Rooftop / Building A", Set.of("outdoor")));

            assertThat(repository.findById(device.id())).isPresent();
            assertThat(device.status()).isEqualTo(DeviceStatus.PENDING);
        }

        @Test
        @DisplayName("rejects a duplicate device name (case-insensitive)")
        void rejectsDuplicateName() {
            service.registerDevice(new RegisterDeviceCommand(
                    "Gateway 1", null, DeviceType.GATEWAY, null, Set.of()));

            assertThatThrownBy(() -> service.registerDevice(new RegisterDeviceCommand(
                    "gateway 1", null, DeviceType.GATEWAY, null, Set.of())))
                    .isInstanceOf(InvalidDomainStateException.class)
                    .hasMessageContaining("already exists");
        }
    }

    @Nested
    @DisplayName("getDevice")
    class GetDevice {

        @Test
        @DisplayName("throws EntityNotFoundException for an unknown id")
        void throwsForUnknownId() {
            assertThatThrownBy(() -> service.getDevice(DeviceId.generate()))
                    .isInstanceOf(EntityNotFoundException.class)
                    .hasMessageContaining("Device");
        }

        @Test
        @DisplayName("returns the device for a known id")
        void returnsKnownDevice() {
            Device registered = service.registerDevice(new RegisterDeviceCommand(
                    "Gateway 1", null, DeviceType.GATEWAY, null, Set.of()));

            Device fetched = service.getDevice(registered.id());

            assertThat(fetched.id()).isEqualTo(registered.id());
        }
    }

    @Nested
    @DisplayName("renameDevice")
    class RenameDevice {

        @Test
        @DisplayName("renames successfully when the new name is free")
        void renamesSuccessfully() {
            Device device = service.registerDevice(new RegisterDeviceCommand(
                    "Gateway 1", null, DeviceType.GATEWAY, null, Set.of()));

            Device renamed = service.renameDevice(device.id(), "Gateway Prime");

            assertThat(renamed.name()).isEqualTo("Gateway Prime");
        }

        @Test
        @DisplayName("rejects renaming to a name already used by a different device")
        void rejectsConflictingRename() {
            service.registerDevice(new RegisterDeviceCommand("Gateway 1", null, DeviceType.GATEWAY, null, Set.of()));
            Device second = service.registerDevice(new RegisterDeviceCommand("Gateway 2", null, DeviceType.GATEWAY, null, Set.of()));

            assertThatThrownBy(() -> service.renameDevice(second.id(), "Gateway 1"))
                    .isInstanceOf(InvalidDomainStateException.class);
        }

        @Test
        @DisplayName("allows renaming a device to its own current name (no-op)")
        void allowsRenamingToOwnName() {
            Device device = service.registerDevice(new RegisterDeviceCommand("Gateway 1", null, DeviceType.GATEWAY, null, Set.of()));

            Device renamed = service.renameDevice(device.id(), "Gateway 1");

            assertThat(renamed.name()).isEqualTo("Gateway 1");
        }
    }

    @Nested
    @DisplayName("sensor management")
    class SensorManagement {

        @Test
        @DisplayName("adds a sensor to an existing device")
        void addsSensor() {
            Device device = service.registerDevice(new RegisterDeviceCommand("Gateway 1", null, DeviceType.GATEWAY, null, Set.of()));

            Device updated = service.addSensor(device.id(), new RegisterSensorCommand(
                    "Uplink Voltage", MetricType.VOLTAGE, "V", SensorDataType.NUMERIC, null, null, null, null));

            assertThat(updated.sensors()).hasSize(1);
            assertThat(updated.sensors().get(0).name()).isEqualTo("Uplink Voltage");
        }

        @Test
        @DisplayName("throws EntityNotFoundException when adding a sensor to an unknown device")
        void addSensorThrowsForUnknownDevice() {
            RegisterSensorCommand command = new RegisterSensorCommand(
                    "Voltage", MetricType.VOLTAGE, "V", SensorDataType.NUMERIC, null, null, null, null);

            assertThatThrownBy(() -> service.addSensor(DeviceId.generate(), command))
                    .isInstanceOf(EntityNotFoundException.class);
        }

        @Test
        @DisplayName("removes a sensor from a device")
        void removesSensor() {
            Device device = service.registerDevice(new RegisterDeviceCommand("Gateway 1", null, DeviceType.GATEWAY, null, Set.of()));
            Device withSensor = service.addSensor(device.id(), new RegisterSensorCommand(
                    "Voltage", MetricType.VOLTAGE, "V", SensorDataType.NUMERIC, null, null, null, null));
            var sensorId = withSensor.sensors().get(0).id();

            Device withoutSensor = service.removeSensor(device.id(), sensorId);

            assertThat(withoutSensor.sensors()).isEmpty();
        }
    }

    @Nested
    @DisplayName("lifecycle operations")
    class LifecycleOperations {

        @Test
        @DisplayName("disables and then archives a device")
        void disablesThenArchives() {
            Device device = service.registerDevice(new RegisterDeviceCommand("Gateway 1", null, DeviceType.GATEWAY, null, Set.of()));

            service.disableDevice(device.id());
            Device archived = service.archiveDevice(device.id());

            assertThat(archived.status()).isEqualTo(DeviceStatus.ARCHIVED);
        }

        @Test
        @DisplayName("listActiveDevices excludes archived devices")
        void listActiveExcludesArchived() {
            Device active = service.registerDevice(new RegisterDeviceCommand("Gateway 1", null, DeviceType.GATEWAY, null, Set.of()));
            Device toArchive = service.registerDevice(new RegisterDeviceCommand("Gateway 2", null, DeviceType.GATEWAY, null, Set.of()));
            service.archiveDevice(toArchive.id());

            var activeDevices = service.listActiveDevices();

            assertThat(activeDevices).extracting(Device::id).containsExactly(active.id());
        }
    }
}
