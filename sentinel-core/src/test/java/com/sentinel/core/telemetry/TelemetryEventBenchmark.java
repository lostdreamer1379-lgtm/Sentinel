package com.sentinel.core.telemetry;

import com.sentinel.core.device.DeviceId;
import com.sentinel.core.sensor.SensorId;
import org.openjdk.jmh.annotations.Benchmark;
import org.openjdk.jmh.annotations.BenchmarkMode;
import org.openjdk.jmh.annotations.Level;
import org.openjdk.jmh.annotations.Measurement;
import org.openjdk.jmh.annotations.Mode;
import org.openjdk.jmh.annotations.OutputTimeUnit;
import org.openjdk.jmh.annotations.Scope;
import org.openjdk.jmh.annotations.Setup;
import org.openjdk.jmh.annotations.State;
import org.openjdk.jmh.annotations.Warmup;

import java.time.Instant;
import java.util.concurrent.TimeUnit;

@BenchmarkMode(Mode.AverageTime)
@OutputTimeUnit(TimeUnit.MICROSECONDS)
@Warmup(iterations = 3, time = 1)
@Measurement(iterations = 5, time = 1)
@State(Scope.Thread)
public class TelemetryEventBenchmark {
    private DeviceId deviceId;
    private SensorId sensorId;
    private Instant timestamp;
    private long sequence;

    @Setup(Level.Trial)
    public void setup() {
        deviceId = DeviceId.generate();
        sensorId = SensorId.generate();
        timestamp = Instant.now();
    }

    @Benchmark
    public TelemetryEvent recordValidEvent() {
        return TelemetryEvent.record(
                deviceId, sensorId, 21.5, "C",
                timestamp.plusMillis(sequence++), sequence, TelemetrySource.SIMULATOR);
    }
}
