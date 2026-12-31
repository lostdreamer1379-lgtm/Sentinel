package com.sentinel.core.telemetry;

import com.sentinel.core.device.DeviceId;
import com.sentinel.core.sensor.SensorId;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("TelemetryAggregate (via InMemoryTelemetryRepository.aggregate)")
class TelemetryAggregateTest {

    private final DeviceId deviceId = DeviceId.generate();
    private final SensorId sensorId = SensorId.generate();
    private final InMemoryTelemetryRepository repository = new InMemoryTelemetryRepository();

    @Test
    @DisplayName("returns an empty aggregate when there is no telemetry in the window")
    void emptyWindowReturnsEmptyAggregate() {
        Instant now = Instant.now();

        TelemetryAggregate result = repository.aggregate(sensorId, now.minus(Duration.ofHours(1)), now);

        assertThat(result.count()).isZero();
        assertThat(result.minValue()).isZero();
        assertThat(result.maxValue()).isZero();
        assertThat(result.averageValue()).isZero();
    }

    @Test
    @DisplayName("computes min/max/avg/count correctly over several readings")
    void computesStatisticsCorrectly() {
        Instant now = Instant.now();
        repository.save(TelemetryEvent.record(deviceId, sensorId, 10.0, "°C", now.minusSeconds(30), null, TelemetrySource.SIMULATOR));
        repository.save(TelemetryEvent.record(deviceId, sensorId, 20.0, "°C", now.minusSeconds(20), null, TelemetrySource.SIMULATOR));
        repository.save(TelemetryEvent.record(deviceId, sensorId, 30.0, "°C", now.minusSeconds(10), null, TelemetrySource.SIMULATOR));

        TelemetryAggregate result = repository.aggregate(sensorId, now.minus(Duration.ofMinutes(1)), now);

        assertThat(result.count()).isEqualTo(3);
        assertThat(result.minValue()).isEqualTo(10.0);
        assertThat(result.maxValue()).isEqualTo(30.0);
        assertThat(result.averageValue()).isEqualTo(20.0);
    }

    @Test
    @DisplayName("excludes readings outside the window")
    void excludesReadingsOutsideWindow() {
        Instant now = Instant.now();
        repository.save(TelemetryEvent.record(deviceId, sensorId, 999.0, "°C", now.minus(Duration.ofHours(5)), null, TelemetrySource.SIMULATOR));
        repository.save(TelemetryEvent.record(deviceId, sensorId, 25.0, "°C", now.minusSeconds(10), null, TelemetrySource.SIMULATOR));

        TelemetryAggregate result = repository.aggregate(sensorId, now.minus(Duration.ofMinutes(1)), now);

        assertThat(result.count()).isEqualTo(1);
        assertThat(result.maxValue()).isEqualTo(25.0);
    }
}
