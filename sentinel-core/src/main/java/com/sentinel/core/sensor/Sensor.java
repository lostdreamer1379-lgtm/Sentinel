package com.sentinel.core.sensor;

import com.sentinel.core.device.DeviceId;
import com.sentinel.core.exception.InvalidDomainStateException;

import java.util.Objects;
import java.util.Optional;
import java.util.OptionalDouble;

/**
 * A configured sensor belonging to a device.
 *
 * <p>{@code Sensor} is intentionally a mutable class rather than a record:
 * unlike the identifier value objects, a sensor has an identity that
 * persists across changes to its own fields (renaming a sensor or adjusting
 * its thresholds does not make it a different sensor), which is exactly the
 * entity-vs-value-object distinction from domain-driven design. Equality is
 * therefore based on {@link #id}, not on field values.</p>
 *
 * <p>This class encapsulates every invariant a sensor must satisfy — valid
 * range ordering, threshold ordering, non-blank naming — behind its
 * constructor and mutator methods. Nothing outside this class, including
 * the persistence layer, can construct a {@code Sensor} that violates these
 * rules, which is what "encapsulation of domain rules" (Section 2.2 of the
 * product brief) means in practice rather than as a buzzword.</p>
 */
public final class Sensor {

    private final SensorId id;
    private final DeviceId deviceId;
    private String name;
    private MetricType metricType;
    private String unit;
    private SensorDataType dataType;
    private Double minimumValue;
    private Double maximumValue;
    private Double warningThreshold;
    private Double criticalThreshold;
    private boolean enabled;

    private Sensor(SensorId id, DeviceId deviceId, String name, MetricType metricType, String unit,
                    SensorDataType dataType, Double minimumValue, Double maximumValue,
                    Double warningThreshold, Double criticalThreshold, boolean enabled) {
        this.id = id;
        this.deviceId = deviceId;
        this.name = name;
        this.metricType = metricType;
        this.unit = unit;
        this.dataType = dataType;
        this.minimumValue = minimumValue;
        this.maximumValue = maximumValue;
        this.warningThreshold = warningThreshold;
        this.criticalThreshold = criticalThreshold;
        this.enabled = enabled;
    }

    /**
     * Registers a brand-new sensor on a device. This is the path exercised
     * when a user configures sensors through the UI — notice it takes no
     * code-level knowledge of which metrics "exist"; {@link MetricType} plus
     * free-text {@code name}/{@code unit} is what makes new sensor kinds
     * possible without touching this class.
     */
    public static Sensor register(DeviceId deviceId, String name, MetricType metricType, String unit,
                                   SensorDataType dataType, Double minimumValue, Double maximumValue,
                                   Double warningThreshold, Double criticalThreshold) {
        Objects.requireNonNull(deviceId, "deviceId must not be null");
        Sensor sensor = new Sensor(SensorId.generate(), deviceId, name, metricType, unit, dataType,
                minimumValue, maximumValue, warningThreshold, criticalThreshold, true);
        sensor.validate();
        return sensor;
    }

    /**
     * Reconstructs a {@code Sensor} from persisted state. Distinct from
     * {@link #register} because rehydration must not generate a new
     * identifier, but it still runs through {@link #validate()} so that a
     * row that was somehow corrupted in the database cannot silently
     * produce an invalid in-memory sensor.
     */
    public static Sensor reconstruct(SensorId id, DeviceId deviceId, String name, MetricType metricType,
                                      String unit, SensorDataType dataType, Double minimumValue,
                                      Double maximumValue, Double warningThreshold, Double criticalThreshold,
                                      boolean enabled) {
        Sensor sensor = new Sensor(id, deviceId, name, metricType, unit, dataType, minimumValue,
                maximumValue, warningThreshold, criticalThreshold, enabled);
        sensor.validate();
        return sensor;
    }

    private void validate() {
        if (name == null || name.isBlank()) {
            throw new InvalidDomainStateException("Sensor name must not be blank");
        }
        if (metricType == null) {
            throw new InvalidDomainStateException("Sensor metric type must not be null");
        }
        if (dataType == null) {
            throw new InvalidDomainStateException("Sensor data type must not be null");
        }
        if (minimumValue != null && maximumValue != null && minimumValue > maximumValue) {
            throw new InvalidDomainStateException(
                    "Sensor minimumValue (" + minimumValue + ") must not exceed maximumValue (" + maximumValue + ")");
        }
        if (warningThreshold != null && criticalThreshold != null
                && warningThreshold.doubleValue() == criticalThreshold.doubleValue()) {
            // Threshold ordering is direction-aware: for most metrics "critical" is a higher
            // value than "warning" (e.g. temperature), but for a metric like battery percentage
            // the dangerous direction is downward, so warning > critical is valid there instead.
            // The one case that is unambiguous nonsense regardless of direction is the two
            // thresholds being numerically equal, which makes the warning state unreachable
            // (evaluate() would report CRITICAL the instant WARNING would have fired).
            throw new InvalidDomainStateException(
                    "Sensor warningThreshold and criticalThreshold must not be equal");
        }
    }

    public void rename(String newName) {
        if (newName == null || newName.isBlank()) {
            throw new InvalidDomainStateException("Sensor name must not be blank");
        }
        this.name = newName;
    }

    public void updateThresholds(Double warningThreshold, Double criticalThreshold) {
        Double previousWarning = this.warningThreshold;
        Double previousCritical = this.criticalThreshold;
        this.warningThreshold = warningThreshold;
        this.criticalThreshold = criticalThreshold;
        try {
            validate();
        } catch (InvalidDomainStateException ex) {
            // Roll back on failure so this entity never sits in memory in an invalid state.
            this.warningThreshold = previousWarning;
            this.criticalThreshold = previousCritical;
            throw ex;
        }
    }

    public void updateRange(Double minimumValue, Double maximumValue) {
        Double previousMin = this.minimumValue;
        Double previousMax = this.maximumValue;
        this.minimumValue = minimumValue;
        this.maximumValue = maximumValue;
        try {
            validate();
        } catch (InvalidDomainStateException ex) {
            this.minimumValue = previousMin;
            this.maximumValue = previousMax;
            throw ex;
        }
    }

    public void enable() {
        this.enabled = true;
    }

    public void disable() {
        this.enabled = false;
    }

    /**
     * Evaluates a raw reading against this sensor's configured thresholds.
     * Returns empty when the sensor has no thresholds configured, is
     * disabled, or the value is within normal range. This is deliberately
     * the only piece of "is this reading bad?" logic on {@code Sensor}
     * itself; the fuller rule-based anomaly engine (sustained violations,
     * spikes, stale telemetry) is a separate Phase 5 concern that consumes
     * this basic check rather than duplicating it.
     */
    public Optional<ThresholdViolation> evaluate(double value) {
        if (!enabled) {
            return Optional.empty();
        }
        OptionalDouble warning = warningThreshold != null ? OptionalDouble.of(warningThreshold) : OptionalDouble.empty();
        OptionalDouble critical = criticalThreshold != null ? OptionalDouble.of(criticalThreshold) : OptionalDouble.empty();
        if (warning.isEmpty() && critical.isEmpty()) {
            return Optional.empty();
        }

        boolean dangerIsAbove = isDangerDirectionAbove();

        if (critical.isPresent() && isBeyond(value, critical.getAsDouble(), dangerIsAbove)) {
            return Optional.of(new ThresholdViolation(ThresholdViolation.Level.CRITICAL, value, critical.getAsDouble()));
        }
        if (warning.isPresent() && isBeyond(value, warning.getAsDouble(), dangerIsAbove)) {
            return Optional.of(new ThresholdViolation(ThresholdViolation.Level.WARNING, value, warning.getAsDouble()));
        }
        return Optional.empty();
    }

    private boolean isBeyond(double value, double threshold, boolean dangerIsAbove) {
        return dangerIsAbove ? value >= threshold : value <= threshold;
    }

    /**
     * Determines whether "dangerous" means the value rising above the
     * threshold (temperature, CO2, vibration, pressure...) or falling below
     * it (battery percentage being the obvious case). Inferred from
     * threshold ordering when both are present; metric type is the fallback
     * for the single-threshold case.
     */
    private boolean isDangerDirectionAbove() {
        if (warningThreshold != null && criticalThreshold != null) {
            return criticalThreshold > warningThreshold;
        }
        return metricType != MetricType.BATTERY_PERCENTAGE;
    }

    public SensorId id() {
        return id;
    }

    public DeviceId deviceId() {
        return deviceId;
    }

    public String name() {
        return name;
    }

    public MetricType metricType() {
        return metricType;
    }

    public String unit() {
        return unit;
    }

    public SensorDataType dataType() {
        return dataType;
    }

    public Double minimumValue() {
        return minimumValue;
    }

    public Double maximumValue() {
        return maximumValue;
    }

    public Double warningThreshold() {
        return warningThreshold;
    }

    public Double criticalThreshold() {
        return criticalThreshold;
    }

    public boolean enabled() {
        return enabled;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Sensor sensor)) return false;
        return id.equals(sensor.id);
    }

    @Override
    public int hashCode() {
        return id.hashCode();
    }

    @Override
    public String toString() {
        return "Sensor{id=" + id + ", name='" + name + "', metricType=" + metricType + ", enabled=" + enabled + "}";
    }

    /**
     * Result of evaluating a reading against a sensor's thresholds. A small
     * immutable record rather than a boolean + out-parameters, so callers
     * get a self-describing result they can pass around, log, or turn
     * directly into an {@code Anomaly} in Phase 5.
     */
    public record ThresholdViolation(Level level, double observedValue, double threshold) {
        public enum Level { WARNING, CRITICAL }
    }
}
