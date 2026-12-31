package com.sentinel.core.device;

import com.sentinel.core.exception.InvalidDomainStateException;
import com.sentinel.core.sensor.MetricType;
import com.sentinel.core.sensor.Sensor;
import com.sentinel.core.sensor.SensorDataType;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DisplayName("Sensor")
class SensorTest {

    private final DeviceId deviceId = DeviceId.generate();

    @Nested
    @DisplayName("registration")
    class Registration {

        @Test
        @DisplayName("registers successfully with valid fields")
        void registersWithValidFields() {
            Sensor sensor = Sensor.register(deviceId, "Cabin Temperature", MetricType.TEMPERATURE, "°C",
                    SensorDataType.NUMERIC, -20.0, 60.0, 35.0, 45.0);

            assertThat(sensor.name()).isEqualTo("Cabin Temperature");
            assertThat(sensor.deviceId()).isEqualTo(deviceId);
            assertThat(sensor.enabled()).isTrue();
        }

        @Test
        @DisplayName("rejects a blank name")
        void rejectsBlankName() {
            assertThatThrownBy(() -> Sensor.register(deviceId, "   ", MetricType.TEMPERATURE, "°C",
                    SensorDataType.NUMERIC, null, null, null, null))
                    .isInstanceOf(InvalidDomainStateException.class)
                    .hasMessageContaining("blank");
        }

        @Test
        @DisplayName("rejects minimumValue greater than maximumValue")
        void rejectsInvertedRange() {
            assertThatThrownBy(() -> Sensor.register(deviceId, "Pressure", MetricType.PRESSURE, "hPa",
                    SensorDataType.NUMERIC, 100.0, 50.0, null, null))
                    .isInstanceOf(InvalidDomainStateException.class)
                    .hasMessageContaining("minimumValue");
        }

        @Test
        @DisplayName("rejects equal warning and critical thresholds")
        void rejectsEqualThresholds() {
            assertThatThrownBy(() -> Sensor.register(deviceId, "Voltage", MetricType.VOLTAGE, "V",
                    SensorDataType.NUMERIC, null, null, 10.0, 10.0))
                    .isInstanceOf(InvalidDomainStateException.class)
                    .hasMessageContaining("must not be equal");
        }
    }

    @Nested
    @DisplayName("threshold evaluation")
    class ThresholdEvaluation {

        @Test
        @DisplayName("reports no violation when value is within range (ascending-danger metric)")
        void noViolationWithinRange() {
            Sensor sensor = Sensor.register(deviceId, "Temperature", MetricType.TEMPERATURE, "°C",
                    SensorDataType.NUMERIC, -20.0, 80.0, 35.0, 45.0);

            assertThat(sensor.evaluate(20.0)).isEmpty();
        }

        @Test
        @DisplayName("reports WARNING when value crosses the warning threshold but not critical")
        void reportsWarning() {
            Sensor sensor = Sensor.register(deviceId, "Temperature", MetricType.TEMPERATURE, "°C",
                    SensorDataType.NUMERIC, -20.0, 80.0, 35.0, 45.0);

            var violation = sensor.evaluate(38.0);

            assertThat(violation).isPresent();
            assertThat(violation.get().level()).isEqualTo(Sensor.ThresholdViolation.Level.WARNING);
        }

        @Test
        @DisplayName("reports CRITICAL when value crosses the critical threshold")
        void reportsCritical() {
            Sensor sensor = Sensor.register(deviceId, "Temperature", MetricType.TEMPERATURE, "°C",
                    SensorDataType.NUMERIC, -20.0, 80.0, 35.0, 45.0);

            var violation = sensor.evaluate(50.0);

            assertThat(violation).isPresent();
            assertThat(violation.get().level()).isEqualTo(Sensor.ThresholdViolation.Level.CRITICAL);
        }

        @Test
        @DisplayName("treats low battery percentage as the dangerous direction")
        void batteryDangerDirectionIsDownward() {
            Sensor sensor = Sensor.register(deviceId, "Battery", MetricType.BATTERY_PERCENTAGE, "%",
                    SensorDataType.NUMERIC, 0.0, 100.0, 20.0, 10.0);

            assertThat(sensor.evaluate(90.0)).isEmpty();
            assertThat(sensor.evaluate(15.0).get().level()).isEqualTo(Sensor.ThresholdViolation.Level.WARNING);
            assertThat(sensor.evaluate(5.0).get().level()).isEqualTo(Sensor.ThresholdViolation.Level.CRITICAL);
        }

        @Test
        @DisplayName("disabled sensors never report violations")
        void disabledSensorNeverViolates() {
            Sensor sensor = Sensor.register(deviceId, "Temperature", MetricType.TEMPERATURE, "°C",
                    SensorDataType.NUMERIC, -20.0, 80.0, 35.0, 45.0);
            sensor.disable();

            assertThat(sensor.evaluate(99.0)).isEmpty();
        }

        @Test
        @DisplayName("sensor with no thresholds configured never reports violations")
        void noThresholdsConfigured() {
            Sensor sensor = Sensor.register(deviceId, "Custom Metric", MetricType.CUSTOM, "units",
                    SensorDataType.NUMERIC, null, null, null, null);

            assertThat(sensor.evaluate(1_000_000.0)).isEmpty();
        }
    }

    @Nested
    @DisplayName("mutation")
    class Mutation {

        @Test
        @DisplayName("updateThresholds rolls back on validation failure")
        void updateThresholdsRollsBackOnFailure() {
            Sensor sensor = Sensor.register(deviceId, "Voltage", MetricType.VOLTAGE, "V",
                    SensorDataType.NUMERIC, null, null, 10.0, 20.0);

            assertThatThrownBy(() -> sensor.updateThresholds(5.0, 5.0))
                    .isInstanceOf(InvalidDomainStateException.class);

            // Original, valid thresholds must still be in effect.
            assertThat(sensor.warningThreshold()).isEqualTo(10.0);
            assertThat(sensor.criticalThreshold()).isEqualTo(20.0);
        }

        @Test
        @DisplayName("rename rejects a blank name")
        void renameRejectsBlank() {
            Sensor sensor = Sensor.register(deviceId, "Voltage", MetricType.VOLTAGE, "V",
                    SensorDataType.NUMERIC, null, null, null, null);

            assertThatThrownBy(() -> sensor.rename(" ")).isInstanceOf(InvalidDomainStateException.class);
            assertThat(sensor.name()).isEqualTo("Voltage");
        }
    }
}
