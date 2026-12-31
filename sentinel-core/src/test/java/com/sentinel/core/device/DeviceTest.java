package com.sentinel.core.device;

import com.sentinel.core.exception.IllegalStateTransitionException;
import com.sentinel.core.exception.InvalidDomainStateException;
import com.sentinel.core.sensor.MetricType;
import com.sentinel.core.sensor.Sensor;
import com.sentinel.core.sensor.SensorDataType;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DisplayName("Device")
class DeviceTest {

    @Nested
    @DisplayName("registration")
    class Registration {

        @Test
        @DisplayName("registers with PENDING status and no sensors")
        void registersAsPending() {
            Device device = Device.register("Weather Station Alpha", "Rooftop unit", DeviceType.ENVIRONMENTAL_STATION,
                    "Rooftop / Building A", Set.of("outdoor", "rooftop"));

            assertThat(device.status()).isEqualTo(DeviceStatus.PENDING);
            assertThat(device.sensors()).isEmpty();
            assertThat(device.tags()).containsExactlyInAnyOrder("outdoor", "rooftop");
        }

        @Test
        @DisplayName("rejects a blank name")
        void rejectsBlankName() {
            assertThatThrownBy(() -> Device.register("", "desc", DeviceType.GATEWAY, "loc", Set.of()))
                    .isInstanceOf(InvalidDomainStateException.class);
        }
    }

    @Nested
    @DisplayName("sensor management")
    class SensorManagement {

        @Test
        @DisplayName("allows adding a new sensor belonging to this device")
        void addsSensor() {
            Device device = Device.register("Gateway 1", null, DeviceType.GATEWAY, null, Set.of());
            Sensor sensor = Sensor.register(device.id(), "Uplink Voltage", MetricType.VOLTAGE, "V",
                    SensorDataType.NUMERIC, null, null, null, null);

            device.addSensor(sensor);

            assertThat(device.sensors()).hasSize(1);
            assertThat(device.findSensor(sensor.id())).contains(sensor);
        }

        @Test
        @DisplayName("rejects a sensor belonging to a different device")
        void rejectsForeignSensor() {
            Device device = Device.register("Gateway 1", null, DeviceType.GATEWAY, null, Set.of());
            Sensor foreignSensor = Sensor.register(DeviceId.generate(), "Voltage", MetricType.VOLTAGE, "V",
                    SensorDataType.NUMERIC, null, null, null, null);

            assertThatThrownBy(() -> device.addSensor(foreignSensor))
                    .isInstanceOf(InvalidDomainStateException.class)
                    .hasMessageContaining("Cannot add sensor");
        }

        @Test
        @DisplayName("rejects a second enabled sensor with a duplicate name")
        void rejectsDuplicateEnabledSensorName() {
            Device device = Device.register("Gateway 1", null, DeviceType.GATEWAY, null, Set.of());
            device.addSensor(Sensor.register(device.id(), "Temperature", MetricType.TEMPERATURE, "°C",
                    SensorDataType.NUMERIC, null, null, null, null));
            Sensor duplicate = Sensor.register(device.id(), "temperature", MetricType.TEMPERATURE, "°C",
                    SensorDataType.NUMERIC, null, null, null, null);

            assertThatThrownBy(() -> device.addSensor(duplicate))
                    .isInstanceOf(InvalidDomainStateException.class)
                    .hasMessageContaining("already has an enabled sensor");
        }

        @Test
        @DisplayName("allows removing a sensor by id")
        void removesSensor() {
            Device device = Device.register("Gateway 1", null, DeviceType.GATEWAY, null, Set.of());
            Sensor sensor = Sensor.register(device.id(), "Temperature", MetricType.TEMPERATURE, "°C",
                    SensorDataType.NUMERIC, null, null, null, null);
            device.addSensor(sensor);

            device.removeSensor(sensor.id());

            assertThat(device.sensors()).isEmpty();
        }

        @Test
        @DisplayName("removing an unknown sensor id throws")
        void removingUnknownSensorThrows() {
            Device device = Device.register("Gateway 1", null, DeviceType.GATEWAY, null, Set.of());

            assertThatThrownBy(() -> device.removeSensor(com.sentinel.core.sensor.SensorId.generate()))
                    .isInstanceOf(InvalidDomainStateException.class);
        }
    }

    @Nested
    @DisplayName("lifecycle transitions")
    class LifecycleTransitions {

        @Test
        @DisplayName("recordHeartbeat moves a PENDING device to ONLINE")
        void heartbeatMovesPendingToOnline() {
            Device device = Device.register("Gateway 1", null, DeviceType.GATEWAY, null, Set.of());

            device.recordHeartbeat(java.time.Instant.now());

            assertThat(device.status()).isEqualTo(DeviceStatus.ONLINE);
            assertThat(device.lastSeenAt()).isPresent();
        }

        @Test
        @DisplayName("recordHeartbeat moves an OFFLINE device back to ONLINE")
        void heartbeatRecoversOfflineDevice() {
            Device device = Device.register("Gateway 1", null, DeviceType.GATEWAY, null, Set.of());
            device.recordHeartbeat(java.time.Instant.now());
            device.markOffline();
            assertThat(device.status()).isEqualTo(DeviceStatus.OFFLINE);

            device.recordHeartbeat(java.time.Instant.now());

            assertThat(device.status()).isEqualTo(DeviceStatus.ONLINE);
        }

        @Test
        @DisplayName("disable then archive is allowed")
        void disableThenArchive() {
            Device device = Device.register("Gateway 1", null, DeviceType.GATEWAY, null, Set.of());

            device.disable();
            assertThat(device.status()).isEqualTo(DeviceStatus.DISABLED);

            device.archive();
            assertThat(device.status()).isEqualTo(DeviceStatus.ARCHIVED);
        }

        @Test
        @DisplayName("archiving twice is rejected")
        void archivingTwiceRejected() {
            Device device = Device.register("Gateway 1", null, DeviceType.GATEWAY, null, Set.of());
            device.archive();

            assertThatThrownBy(device::archive).isInstanceOf(IllegalStateTransitionException.class);
        }

        @Test
        @DisplayName("an archived device cannot be disabled or re-enabled")
        void archivedDeviceIsTerminal() {
            Device device = Device.register("Gateway 1", null, DeviceType.GATEWAY, null, Set.of());
            device.archive();

            assertThatThrownBy(device::disable).isInstanceOf(IllegalStateTransitionException.class);
            assertThatThrownBy(device::enable).isInstanceOf(IllegalStateTransitionException.class);
        }
    }
}
