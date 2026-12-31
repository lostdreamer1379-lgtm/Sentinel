package com.sentinel.core.telemetry;

import com.sentinel.core.device.DeviceId;
import com.sentinel.core.exception.InvalidDomainStateException;
import com.sentinel.core.sensor.SensorId;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DisplayName("TelemetryEvent")
class TelemetryEventTest {

    private final DeviceId deviceId = DeviceId.generate();
    private final SensorId sensorId = SensorId.generate();

    @Test
    @DisplayName("records successfully with valid fields")
    void recordsSuccessfully() {
        TelemetryEvent event = TelemetryEvent.record(deviceId, sensorId, 23.5, "°C", Instant.now(), 1L, TelemetrySource.SIMULATOR);

        assertThat(event.value()).isEqualTo(23.5);
        assertThat(event.sequenceNumber()).hasValue(1L);
        assertThat(event.source()).isEqualTo(TelemetrySource.SIMULATOR);
    }

    @Test
    @DisplayName("rejects a NaN value")
    void rejectsNaN() {
        assertThatThrownBy(() -> TelemetryEvent.record(deviceId, sensorId, Double.NaN, "°C", Instant.now(), null, TelemetrySource.SIMULATOR))
                .isInstanceOf(InvalidDomainStateException.class)
                .hasMessageContaining("finite");
    }

    @Test
    @DisplayName("rejects an infinite value")
    void rejectsInfinite() {
        assertThatThrownBy(() -> TelemetryEvent.record(deviceId, sensorId, Double.POSITIVE_INFINITY, "°C", Instant.now(), null, TelemetrySource.SIMULATOR))
                .isInstanceOf(InvalidDomainStateException.class);
    }

    @Test
    @DisplayName("rejects a timestamp implausibly in the future")
    void rejectsImplausibleFutureTimestamp() {
        Instant farFuture = Instant.now().plus(Duration.ofHours(1));
        assertThatThrownBy(() -> TelemetryEvent.record(deviceId, sensorId, 1.0, "°C", farFuture, null, TelemetrySource.SIMULATOR))
                .isInstanceOf(InvalidDomainStateException.class)
                .hasMessageContaining("implausibly after");
    }

    @Test
    @DisplayName("allows a timestamp within the small clock-skew tolerance")
    void allowsSmallClockSkew() {
        Instant slightlyFuture = Instant.now().plusSeconds(10);
        TelemetryEvent event = TelemetryEvent.record(deviceId, sensorId, 1.0, "°C", slightlyFuture, null, TelemetrySource.SIMULATOR);
        assertThat(event.eventTimestamp()).isEqualTo(slightlyFuture);
    }

    @Test
    @DisplayName("isOutOfOrder detects an event older than the tolerance window")
    void detectsOutOfOrder() {
        Instant eventTime = Instant.now().minus(Duration.ofMinutes(5));
        TelemetryEvent event = TelemetryEvent.record(deviceId, sensorId, 1.0, "°C", eventTime, null, TelemetrySource.SIMULATOR);

        boolean outOfOrder = event.isOutOfOrder(Instant.now(), Duration.ofSeconds(5));

        assertThat(outOfOrder).isTrue();
    }

    @Test
    @DisplayName("isOutOfOrder is false for a recent event within tolerance")
    void notOutOfOrderWithinTolerance() {
        TelemetryEvent event = TelemetryEvent.record(deviceId, sensorId, 1.0, "°C", Instant.now(), null, TelemetrySource.SIMULATOR);

        boolean outOfOrder = event.isOutOfOrder(Instant.now(), Duration.ofSeconds(5));

        assertThat(outOfOrder).isFalse();
    }

    @Test
    @DisplayName("sequenceNumber is empty when not provided")
    void sequenceNumberEmptyWhenNull() {
        TelemetryEvent event = TelemetryEvent.record(deviceId, sensorId, 1.0, "°C", Instant.now(), null, TelemetrySource.DEVICE);

        assertThat(event.sequenceNumber()).isEmpty();
    }
}
