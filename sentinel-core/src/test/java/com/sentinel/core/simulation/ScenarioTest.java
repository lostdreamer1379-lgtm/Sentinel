package com.sentinel.core.simulation;

import com.sentinel.core.device.DeviceId;
import com.sentinel.core.sensor.MetricType;
import com.sentinel.core.sensor.Sensor;
import com.sentinel.core.sensor.SensorDataType;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.Optional;
import java.util.random.RandomGenerator;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("Simulation scenarios")
class ScenarioTest {

    private final Sensor sensor = Sensor.register(DeviceId.generate(), "Temperature", MetricType.TEMPERATURE, "°C",
            SensorDataType.NUMERIC, 0.0, 100.0, 60.0, 80.0);
    private final RandomGenerator random = RandomGenerator.of("L64X128MixRandom");

    @Nested
    @DisplayName("NormalOperationScenario")
    class NormalOperation {

        @Test
        @DisplayName("always produces a value (never empty)")
        void alwaysProducesValue() {
            NormalOperationScenario scenario = new NormalOperationScenario();

            for (long tick = 0; tick < 20; tick++) {
                assertThat(scenario.nextValue(sensor, tick, random)).isPresent();
            }
        }

        @Test
        @DisplayName("stays within the sensor's configured range")
        void staysWithinRange() {
            NormalOperationScenario scenario = new NormalOperationScenario();

            for (long tick = 0; tick < 50; tick++) {
                double value = scenario.nextValue(sensor, tick, random).orElseThrow();
                assertThat(value).isBetween(sensor.minimumValue(), sensor.maximumValue());
            }
        }

        @Test
        @DisplayName("reports its own type")
        void reportsType() {
            assertThat(new NormalOperationScenario().type()).isEqualTo(ScenarioType.NORMAL_OPERATION);
        }
    }

    @Nested
    @DisplayName("TemperatureSpikeScenario")
    class TemperatureSpike {

        @Test
        @DisplayName("ramps toward and past the critical threshold over time")
        void rampsTowardCritical() {
            TemperatureSpikeScenario scenario = new TemperatureSpikeScenario();

            double early = scenario.nextValue(sensor, 0, random).orElseThrow();
            double late = scenario.nextValue(sensor, 30, random).orElseThrow();

            assertThat(late).isGreaterThan(early);
            assertThat(late).isGreaterThan(sensor.criticalThreshold());
        }
    }

    @Nested
    @DisplayName("BatteryDrainScenario")
    class BatteryDrain {

        @Test
        @DisplayName("decreases over time toward the sensor's minimum")
        void decreasesOverTime() {
            BatteryDrainScenario scenario = new BatteryDrainScenario();

            double early = scenario.nextValue(sensor, 0, random).orElseThrow();
            double late = scenario.nextValue(sensor, 50, random).orElseThrow();

            assertThat(late).isLessThan(early);
            assertThat(late).isCloseTo(sensor.minimumValue(), org.assertj.core.data.Offset.offset(5.0));
        }
    }

    @Nested
    @DisplayName("DeviceDisconnectionScenario")
    class DeviceDisconnection {

        @Test
        @DisplayName("produces values during the warm-up period")
        void producesValuesDuringWarmUp() {
            DeviceDisconnectionScenario scenario = new DeviceDisconnectionScenario();

            assertThat(scenario.nextValue(sensor, 0, random)).isPresent();
            assertThat(scenario.nextValue(sensor, 5, random)).isPresent();
        }

        @Test
        @DisplayName("goes silent (empty) after the disconnect tick")
        void goesSilentAfterDisconnect() {
            DeviceDisconnectionScenario scenario = new DeviceDisconnectionScenario();

            assertThat(scenario.nextValue(sensor, 15, random)).isEmpty();
            assertThat(scenario.nextValue(sensor, 100, random)).isEmpty();
        }
    }

    @Nested
    @DisplayName("ScenarioFactory")
    class Factory {

        @Test
        @DisplayName("returns a scenario for every ScenarioType constant")
        void returnsScenarioForEveryType() {
            ScenarioFactory factory = new ScenarioFactory();

            for (ScenarioType type : ScenarioType.values()) {
                SimulationScenario scenario = factory.get(type);
                assertThat(scenario.type()).isEqualTo(type);
            }
        }
    }
}
