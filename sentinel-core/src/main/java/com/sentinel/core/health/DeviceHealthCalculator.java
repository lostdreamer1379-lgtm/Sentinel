package com.sentinel.core.health;

import com.sentinel.core.device.Device;
import com.sentinel.core.device.DeviceStatus;
import com.sentinel.core.health.DeviceHealth.HealthFactor;
import com.sentinel.core.sensor.MetricType;
import com.sentinel.core.sensor.Sensor;
import com.sentinel.core.telemetry.TelemetryEvent;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Computes an explainable {@link DeviceHealth} score for a device.
 *
 * <p><b>This is a deliberately documented, fixed-weight scoring formula —
 * never a machine-learned or opaque calculation</b> — per the product
 * brief's Section 5.4 requirement. The weights below are the entire
 * specification of "how health is calculated"; there is no hidden logic
 * elsewhere. If the weights ever change, this Javadoc and
 * {@code docs/DATA_MODEL.md}'s health section must change with them in the
 * same commit.</p>
 *
 * <h2>Scoring breakdown (100 points total)</h2>
 * <ul>
 *   <li><b>Connectivity (40 points)</b> — full marks if {@link DeviceStatus#ONLINE},
 *   zero if {@link DeviceStatus#OFFLINE}, half credit if {@link DeviceStatus#PENDING}
 *   (never connected yet is not as bad as having connected and then gone
 *   silent, but it is not full health either). {@link DeviceStatus#DISABLED}
 *   and {@link DeviceStatus#ARCHIVED} devices are not scored at all — see
 *   {@link #calculate}.</li>
 *   <li><b>Recent telemetry (25 points)</b> — full marks if the most recent
 *   telemetry event (across any of the device's sensors) arrived within
 *   {@link #RECENT_TELEMETRY_FRESH_WINDOW}; linearly decaying credit out to
 *   {@link #RECENT_TELEMETRY_STALE_WINDOW}, zero beyond that or if there is
 *   no telemetry at all. This is deliberately independent of connectivity
 *   status: a device can be nominally ONLINE (recent heartbeat) while its
 *   telemetry has gone stale for other reasons, and this factor is what
 *   surfaces that distinction instead of double-counting connectivity.</li>
 *   <li><b>Sensor status (20 points)</b> — the fraction of the device's
 *   configured sensors that are enabled. A device with several sensors
 *   disabled is operating in a degraded state even if it is perfectly
 *   connected.</li>
 *   <li><b>Battery (15 points)</b> — if the device has one or more
 *   {@link MetricType#BATTERY_PERCENTAGE} sensors, this factor reflects the
 *   lowest recent reading among them (scaled linearly: 100% battery = full
 *   15 points, 0% = zero). If the device has no battery sensor at all
 *   (mains-powered, or simply not modeled), this factor contributes its
 *   full 15 points by default — the absence of a battery sensor is not
 *   itself a health problem.</li>
 * </ul>
 *
 * <h2>Deliberately not yet included (honest gap, not a bug)</h2>
 * <p>The product brief's Section 5.4 also lists "active anomalies" and
 * "critical incidents" as health inputs. Neither {@code Anomaly} nor
 * {@code Incident} exists yet — those are Phase 5. Rather than invent a
 * placeholder anomaly/incident penalty now (which would be exactly the
 * "arbitrary" scoring this class exists to avoid), this calculator uses
 * only the four factors above, and its total intentionally sums to the
 * full 100 points without reserving unused headroom for the Phase 5
 * factors. When Phase 5 adds anomaly/incident penalties, this formula will
 * be rebalanced (new weights for all factors, documented here, in
 * {@code docs/DATA_MODEL.md}, and in that phase's
 * {@code docs/phases/PHASE_5.md}) rather than bolted on as a 101-point
 * scale or similar — see {@code docs/ROADMAP.md}'s Phase 5 preview.</p>
 */
public final class DeviceHealthCalculator {

    private static final int CONNECTIVITY_MAX = 40;
    private static final int TELEMETRY_MAX = 25;
    private static final int SENSOR_STATUS_MAX = 20;
    private static final int BATTERY_MAX = 15;

    private static final Duration RECENT_TELEMETRY_FRESH_WINDOW = Duration.ofMinutes(5);
    private static final Duration RECENT_TELEMETRY_STALE_WINDOW = Duration.ofMinutes(30);

    /**
     * @param device the device to score
     * @param latestEventPerSensor the most recent {@link TelemetryEvent} for each of the
     *                              device's sensors that has any telemetry at all (sensors
     *                              with no telemetry yet are simply absent from this map) —
     *                              supplied by the caller (the Phase 4 backend service) rather
     *                              than queried directly here, which is what keeps this
     *                              calculator itself free of any repository/persistence
     *                              dependency and trivially unit-testable
     * @param now the reference time to measure telemetry staleness against (passed in, not
     *            {@code Instant.now()}, so this method is deterministic and testable)
     */
    public DeviceHealth calculate(Device device, Map<com.sentinel.core.sensor.SensorId, TelemetryEvent> latestEventPerSensor, Instant now) {
        List<HealthFactor> factors = new ArrayList<>();

        factors.add(connectivityFactor(device));
        factors.add(telemetryFreshnessFactor(latestEventPerSensor, now));
        factors.add(sensorStatusFactor(device));
        factors.add(batteryFactor(device, latestEventPerSensor));

        int total = factors.stream().mapToInt(HealthFactor::points).sum();
        int clamped = Math.max(0, Math.min(100, total));

        return new DeviceHealth(device.id(), clamped, factors);
    }

    private HealthFactor connectivityFactor(Device device) {
        DeviceStatus status = device.status();
        return switch (status) {
            case ONLINE -> new HealthFactor("Connectivity", CONNECTIVITY_MAX, CONNECTIVITY_MAX, "Device is online");
            case PENDING -> new HealthFactor("Connectivity", CONNECTIVITY_MAX / 2, CONNECTIVITY_MAX,
                    "Device has not yet reported any telemetry");
            case OFFLINE -> new HealthFactor("Connectivity", 0, CONNECTIVITY_MAX, "Device is offline");
            case DISABLED, ARCHIVED -> new HealthFactor("Connectivity", 0, CONNECTIVITY_MAX,
                    "Device is " + status.name().toLowerCase() + "; not actively monitored");
        };
    }

    private HealthFactor telemetryFreshnessFactor(Map<com.sentinel.core.sensor.SensorId, TelemetryEvent> latestEventPerSensor, Instant now) {
        Optional<Instant> mostRecent = latestEventPerSensor.values().stream()
                .map(TelemetryEvent::eventTimestamp)
                .max(Instant::compareTo);

        if (mostRecent.isEmpty()) {
            return new HealthFactor("Recent Telemetry", 0, TELEMETRY_MAX, "No telemetry has been recorded for this device");
        }

        Duration age = Duration.between(mostRecent.get(), now);
        if (age.compareTo(RECENT_TELEMETRY_FRESH_WINDOW) <= 0) {
            return new HealthFactor("Recent Telemetry", TELEMETRY_MAX, TELEMETRY_MAX,
                    "Most recent telemetry is " + formatAge(age) + " old");
        }
        if (age.compareTo(RECENT_TELEMETRY_STALE_WINDOW) >= 0) {
            return new HealthFactor("Recent Telemetry", 0, TELEMETRY_MAX,
                    "Most recent telemetry is " + formatAge(age) + " old, exceeding the staleness window");
        }

        // Linear decay between the fresh and stale windows.
        double freshMillis = RECENT_TELEMETRY_FRESH_WINDOW.toMillis();
        double staleMillis = RECENT_TELEMETRY_STALE_WINDOW.toMillis();
        double ageMillis = age.toMillis();
        double fraction = 1.0 - ((ageMillis - freshMillis) / (staleMillis - freshMillis));
        int points = (int) Math.round(TELEMETRY_MAX * fraction);

        return new HealthFactor("Recent Telemetry", points, TELEMETRY_MAX,
                "Most recent telemetry is " + formatAge(age) + " old");
    }

    private HealthFactor sensorStatusFactor(Device device) {
        List<Sensor> sensors = device.sensors();
        if (sensors.isEmpty()) {
            return new HealthFactor("Sensor Status", SENSOR_STATUS_MAX, SENSOR_STATUS_MAX, "No sensors configured");
        }
        long enabledCount = sensors.stream().filter(Sensor::enabled).count();
        double fraction = (double) enabledCount / sensors.size();
        int points = (int) Math.round(SENSOR_STATUS_MAX * fraction);
        return new HealthFactor("Sensor Status", points, SENSOR_STATUS_MAX,
                enabledCount + " of " + sensors.size() + " sensors enabled");
    }

    private HealthFactor batteryFactor(Device device, Map<com.sentinel.core.sensor.SensorId, TelemetryEvent> latestEventPerSensor) {
        List<Sensor> batterySensors = device.sensors().stream()
                .filter(s -> s.metricType() == MetricType.BATTERY_PERCENTAGE)
                .toList();

        if (batterySensors.isEmpty()) {
            return new HealthFactor("Battery", BATTERY_MAX, BATTERY_MAX, "No battery sensor configured");
        }

        java.util.OptionalDouble lowest = batterySensors.stream()
                .map(sensor -> latestEventPerSensor.get(sensor.id()))
                .filter(java.util.Objects::nonNull)
                .mapToDouble(TelemetryEvent::value)
                .min();

        if (lowest.isEmpty()) {
            return new HealthFactor("Battery", BATTERY_MAX, BATTERY_MAX, "Battery sensor present but no readings yet");
        }

        double percentage = Math.max(0, Math.min(100, lowest.getAsDouble()));
        int points = (int) Math.round(BATTERY_MAX * (percentage / 100.0));
        return new HealthFactor("Battery", points, BATTERY_MAX,
                "Lowest reported battery level is " + Math.round(percentage) + "%");
    }

    private String formatAge(Duration age) {
        long minutes = age.toMinutes();
        if (minutes < 1) {
            return age.toSeconds() + "s";
        }
        if (minutes < 60) {
            return minutes + "m";
        }
        return age.toHours() + "h " + (minutes % 60) + "m";
    }
}
