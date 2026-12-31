package com.sentinel.core.simulation;

import com.sentinel.core.sensor.Sensor;

import java.util.Optional;
import java.util.random.RandomGenerator;

/**
 * Generates implausible or invalid-looking readings: values wildly outside
 * the sensor's configured range, occasional {@code NaN}, and occasional
 * missed ticks (silence) — the grab-bag of "something is wrong with the
 * sensor itself, not the thing it measures" failure modes. The
 * {@link com.sentinel.core.telemetry.TelemetryProcessingService} pipeline
 * will reject the NaN readings this scenario produces (exercising its
 * {@code Rejected} outcome) while accepting the implausible-but-finite
 * ones (exercising anomaly detection in Phase 5), which is the point of
 * distinguishing "reading is invalid" from "reading is bad" in the first
 * place.
 */
public final class SensorMalfunctionScenario implements SimulationScenario {

    @Override
    public ScenarioType type() {
        return ScenarioType.SENSOR_MALFUNCTION;
    }

    @Override
    public Optional<Double> nextValue(Sensor sensor, long tick, RandomGenerator random) {
        double roll = random.nextDouble();

        if (roll < 0.15) {
            return Optional.empty(); // missed reading
        }
        if (roll < 0.30) {
            return Optional.of(Double.NaN); // invalid reading - the pipeline will reject this
        }
        if (roll < 0.60) {
            // Wildly out of range: several multiples of the sensor's configured maximum (or a
            // large constant when unconfigured), simulating a stuck or miscalibrated sensor.
            double magnitude = sensor.maximumValue() != null ? Math.abs(sensor.maximumValue()) * 10 : 99999.0;
            return Optional.of(random.nextBoolean() ? magnitude : -magnitude);
        }
        // Otherwise, a plausible-looking but still somewhat erratic reading.
        return new NormalOperationScenario().nextValue(sensor, tick, random);
    }
}
