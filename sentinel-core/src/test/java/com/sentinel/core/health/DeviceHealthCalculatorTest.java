package com.sentinel.core.health;

import com.sentinel.core.device.Device;
import com.sentinel.core.device.DeviceType;
import com.sentinel.core.sensor.MetricType;
import com.sentinel.core.sensor.Sensor;
import com.sentinel.core.sensor.SensorDataType;
import com.sentinel.core.sensor.SensorId;
import com.sentinel.core.telemetry.TelemetryEvent;
import com.sentinel.core.telemetry.TelemetrySource;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("DeviceHealthCalculator")
class DeviceHealthCalculatorTest {

    private final DeviceHealthCalculator calculator = new DeviceHealthCalculator();
    private final Instant now = Instant.now();

    @Nested
    @DisplayName("connectivity")
    class Connectivity {

        @Test
        @DisplayName("an online device with fresh telemetry and all sensors enabled scores at or near 100")
        void onlineDeviceWithFreshTelemetryScoresHigh() {
            Device device = Device.register("Gateway 1", null, DeviceType.GATEWAY, null, Set.of());
            Sensor sensor = Sensor.register(device.id(), "Temperature", MetricType.TEMPERATURE, "°C",
                    SensorDataType.NUMERIC, null, null, null, null);
            device.addSensor(sensor);
            device.recordHeartbeat(now);

            TelemetryEvent event = TelemetryEvent.record(device.id(), sensor.id(), 22.0, "°C", now, null, TelemetrySource.SIMULATOR);
            Map<SensorId, TelemetryEvent> latest = Map.of(sensor.id(), event);

            DeviceHealth health = calculator.calculate(device, latest, now);

            assertThat(health.score()).isEqualTo(100);
        }

        @Test
        @DisplayName("an offline device scores zero on connectivity")
        void offlineDeviceScoresZeroConnectivity() {
            Device device = Device.register("Gateway 1", null, DeviceType.GATEWAY, null, Set.of());
            device.recordHeartbeat(now.minusSeconds(3600));
            device.markOffline();

            DeviceHealth health = calculator.calculate(device, Map.of(), now);

            DeviceHealth.HealthFactor connectivity = factor(health, "Connectivity");
            assertThat(connectivity.points()).isZero();
        }

        @Test
        @DisplayName("a pending device gets half credit on connectivity")
        void pendingDeviceGetsHalfCredit() {
            Device device = Device.register("Gateway 1", null, DeviceType.GATEWAY, null, Set.of());

            DeviceHealth health = calculator.calculate(device, Map.of(), now);

            DeviceHealth.HealthFactor connectivity = factor(health, "Connectivity");
            assertThat(connectivity.points()).isEqualTo(15);
        }
    }

    @Nested
    @DisplayName("telemetry freshness")
    class TelemetryFreshness {

        @Test
        @DisplayName("no telemetry at all scores zero on that factor")
        void noTelemetryScoresZero() {
            Device device = Device.register("Gateway 1", null, DeviceType.GATEWAY, null, Set.of());

            DeviceHealth health = calculator.calculate(device, Map.of(), now);

            assertThat(factor(health, "Recent Telemetry").points()).isZero();
        }

        @Test
        @DisplayName("telemetry older than the stale window scores zero")
        void staleTelemetryScoresZero() {
            Device device = Device.register("Gateway 1", null, DeviceType.GATEWAY, null, Set.of());
            Sensor sensor = Sensor.register(device.id(), "Temperature", MetricType.TEMPERATURE, "°C",
                    SensorDataType.NUMERIC, null, null, null, null);
            device.addSensor(sensor);
            Instant oldTimestamp = now.minus(Duration.ofHours(2));
            TelemetryEvent event = TelemetryEvent.record(device.id(), sensor.id(), 22.0, "°C", oldTimestamp, null, TelemetrySource.SIMULATOR);

            DeviceHealth health = calculator.calculate(device, Map.of(sensor.id(), event), now);

            assertThat(factor(health, "Recent Telemetry").points()).isZero();
        }

        @Test
        @DisplayName("telemetry between fresh and stale windows decays linearly")
        void telemetryBetweenWindowsDecaysLinearly() {
            Device device = Device.register("Gateway 1", null, DeviceType.GATEWAY, null, Set.of());
            Sensor sensor = Sensor.register(device.id(), "Temperature", MetricType.TEMPERATURE, "°C",
                    SensorDataType.NUMERIC, null, null, null, null);
            device.addSensor(sensor);
            // Halfway between the 5-minute fresh window and the 30-minute stale window.
            Instant midpoint = now.minus(Duration.ofMinutes(17).plusSeconds(30));
            TelemetryEvent event = TelemetryEvent.record(device.id(), sensor.id(), 22.0, "°C", midpoint, null, TelemetrySource.SIMULATOR);

            DeviceHealth health = calculator.calculate(device, Map.of(sensor.id(), event), now);

            int points = factor(health, "Recent Telemetry").points();
            assertThat(points).isBetween(1, 19); // strictly between 0 and max (20), i.e. partial credit
        }
    }

    @Nested
    @DisplayName("sensor status")
    class SensorStatusTests {

        @Test
        @DisplayName("a device with no sensors configured does not get penalized on sensor status")
        void noSensorsIsNotPenalized() {
            Device device = Device.register("Gateway 1", null, DeviceType.GATEWAY, null, Set.of());

            DeviceHealth health = calculator.calculate(device, Map.of(), now);

            assertThat(factor(health, "Sensor Status").points()).isEqualTo(15);
        }

        @Test
        @DisplayName("half of sensors disabled yields half credit")
        void halfDisabledYieldsHalfCredit() {
            Device device = Device.register("Gateway 1", null, DeviceType.GATEWAY, null, Set.of());
            Sensor s1 = Sensor.register(device.id(), "Temp", MetricType.TEMPERATURE, "°C", SensorDataType.NUMERIC, null, null, null, null);
            Sensor s2 = Sensor.register(device.id(), "Humidity", MetricType.HUMIDITY, "%", SensorDataType.NUMERIC, null, null, null, null);
            device.addSensor(s1);
            device.addSensor(s2);
            s2.disable();

            DeviceHealth health = calculator.calculate(device, Map.of(), now);

            assertThat(factor(health, "Sensor Status").points()).isEqualTo(8); // half of 15 rounds to nearest int
        }
    }

    @Nested
    @DisplayName("battery")
    class BatteryTests {

        @Test
        @DisplayName("a device with no battery sensor gets full battery credit")
        void noBatterySensorGetsFullCredit() {
            Device device = Device.register("Gateway 1", null, DeviceType.GATEWAY, null, Set.of());

            DeviceHealth health = calculator.calculate(device, Map.of(), now);

            assertThat(factor(health, "Battery").points()).isEqualTo(10);
        }

        @Test
        @DisplayName("a low battery reading reduces the battery factor proportionally")
        void lowBatteryReducesScore() {
            Device device = Device.register("Gateway 1", null, DeviceType.GATEWAY, null, Set.of());
            Sensor battery = Sensor.register(device.id(), "Battery", MetricType.BATTERY_PERCENTAGE, "%",
                    SensorDataType.NUMERIC, 0.0, 100.0, 20.0, 10.0);
            device.addSensor(battery);
            TelemetryEvent event = TelemetryEvent.record(device.id(), battery.id(), 20.0, "%", now, null, TelemetrySource.SIMULATOR);

            DeviceHealth health = calculator.calculate(device, Map.of(battery.id(), event), now);

            assertThat(factor(health, "Battery").points()).isEqualTo(2); // 20% of 10 = 2
        }

        @Test
        @DisplayName("takes the lowest reading among multiple battery sensors")
        void takesLowestAmongMultipleBatterySensors() {
            Device device = Device.register("Gateway 1", null, DeviceType.GATEWAY, null, Set.of());
            Sensor battery1 = Sensor.register(device.id(), "Battery A", MetricType.BATTERY_PERCENTAGE, "%", SensorDataType.NUMERIC, 0.0, 100.0, null, null);
            Sensor battery2 = Sensor.register(device.id(), "Battery B", MetricType.BATTERY_PERCENTAGE, "%", SensorDataType.NUMERIC, 0.0, 100.0, null, null);
            device.addSensor(battery1);
            device.addSensor(battery2);
            TelemetryEvent event1 = TelemetryEvent.record(device.id(), battery1.id(), 90.0, "%", now, null, TelemetrySource.SIMULATOR);
            TelemetryEvent event2 = TelemetryEvent.record(device.id(), battery2.id(), 10.0, "%", now, null, TelemetrySource.SIMULATOR);

            DeviceHealth health = calculator.calculate(device, Map.of(battery1.id(), event1, battery2.id(), event2), now);

            assertThat(factor(health, "Battery").explanation()).contains("10%");
        }
    }

    @Nested
    @DisplayName("overall score invariants")
    class OverallScoreInvariants {

        @Test
        @DisplayName("score is always between 0 and 100")
        void scoreIsAlwaysInValidRange() {
            Device worstCase = Device.register("Gateway 1", null, DeviceType.GATEWAY, null, Set.of());
            worstCase.recordHeartbeat(now.minusSeconds(100000));
            worstCase.markOffline();

            DeviceHealth health = calculator.calculate(worstCase, Map.of(), now);

            assertThat(health.score()).isBetween(0, 100);
        }

        @Test
        @DisplayName("every factor is present in the result")
        void everyFactorIsPresent() {
            Device device = Device.register("Gateway 1", null, DeviceType.GATEWAY, null, Set.of());

            DeviceHealth health = calculator.calculate(device, Map.of(), now);

            assertThat(health.factors()).extracting(DeviceHealth.HealthFactor::name)
                    .containsExactlyInAnyOrder("Connectivity", "Recent Telemetry", "Sensor Status", "Battery",
                            "Active Anomalies", "Critical Incidents");
        }

        @Test
        @DisplayName("active anomalies and critical incidents apply documented penalties")
        void anomalyAndIncidentPenaltiesAreIncluded() {
            Device device = Device.register("Gateway 1", null, DeviceType.GATEWAY, null, Set.of());

            DeviceHealth health = calculator.calculate(device, Map.of(), now, 2, 1);

            assertThat(factor(health, "Active Anomalies").points()).isEqualTo(9);
            assertThat(factor(health, "Critical Incidents").points()).isEqualTo(5);
        }
    }

    private DeviceHealth.HealthFactor factor(DeviceHealth health, String name) {
        return health.factors().stream().filter(f -> f.name().equals(name)).findFirst()
                .orElseThrow(() -> new AssertionError("No factor named " + name));
    }
}
