package com.sentinel.core.simulation;

import com.sentinel.core.sensor.Sensor;

import java.util.Optional;
import java.util.random.RandomGenerator;

/**
 * Ramps the reading back toward {@link NormalOperationScenario}'s baseline
 * over a short window, regardless of where the previous scenario left the
 * value. Unlike the other scenarios, {@code RecoveryScenario} does not
 * assume what the "abnormal" starting point was — the ramp target is
 * always the computed normal baseline, so switching a running simulation's
 * scenario to {@code RECOVERY} (Section 5.2's "Change simulation scenario"
 * command, Phase 6) produces a believable return to normal from whatever
 * state the device was previously in, whether that was a temperature
 * spike, battery drain, or voltage instability.
 */
public final class RecoveryScenario implements SimulationScenario {

    private static final long RECOVERY_DURATION_TICKS = 15;

    @Override
    public ScenarioType type() {
        return ScenarioType.RECOVERY;
    }

    @Override
    public Optional<Double> nextValue(Sensor sensor, long tick, RandomGenerator random) {
        double target = NormalOperationScenario.baseline(sensor);
        double range = NormalOperationScenario.rangeWidth(sensor);

        // Recovery doesn't know its own starting point (that lived in whichever scenario ran
        // before it), so it approaches the target asymptotically from "wherever this tick's
        // jitter-free extrapolation would be" rather than requiring external starting-value state.
        double progress = Math.min(1.0, (double) tick / RECOVERY_DURATION_TICKS);
        double residualDeviation = range * 0.4 * (1 - progress);
        double jitter = (random.nextDouble() - 0.5) * 2 * residualDeviation;

        return Optional.of(NormalOperationScenario.clampToRange(sensor, target + jitter));
    }
}
