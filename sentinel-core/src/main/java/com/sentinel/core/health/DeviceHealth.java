package com.sentinel.core.health;

import com.sentinel.core.device.DeviceId;

import java.util.List;

/**
 * The result of evaluating a device's health: an overall score plus the
 * individual factors that produced it.
 *
 * <p>The product brief's Section 5.4 is explicit: "Do not produce arbitrary
 * health percentages" and "Document the calculation." {@link #factors}
 * exists specifically so that number is never opaque — every point gained
 * or lost is traceable to a named {@link HealthFactor}, which is what lets
 * the frontend (and this class's Javadoc, and
 * {@code docs/phases/PHASE_4.md}) show *why* a device's health is 62% and
 * not just that it is.</p>
 *
 * <p>The {@code score} is an integer 0–100, clamped by
 * {@link DeviceHealthCalculator} regardless of how the factors sum, so a
 * pathological combination of penalties can never report a nonsensical
 * negative score or one above 100.</p>
 */
public record DeviceHealth(DeviceId deviceId, int score, List<HealthFactor> factors) {

    public DeviceHealth {
        if (score < 0 || score > 100) {
            throw new IllegalArgumentException("DeviceHealth score must be between 0 and 100, got: " + score);
        }
    }

    /**
     * One named, scored contributor to the overall health score. A
     * positive {@code points} value is a contribution toward full health
     * (e.g. "connectivity: +40, device is online"); a factor whose
     * {@code points} is lower than its {@code maxPoints} represents a
     * partial or full deduction, always with a human-readable
     * {@code explanation} of why — this is the literal mechanism satisfying
     * "do not produce arbitrary health percentages."
     */
    public record HealthFactor(String name, int points, int maxPoints, String explanation) {

        public HealthFactor {
            if (maxPoints <= 0) {
                throw new IllegalArgumentException("HealthFactor maxPoints must be positive, got: " + maxPoints);
            }
            if (points < 0 || points > maxPoints) {
                throw new IllegalArgumentException(
                        "HealthFactor points (" + points + ") must be between 0 and maxPoints (" + maxPoints + ")");
            }
        }
    }
}
