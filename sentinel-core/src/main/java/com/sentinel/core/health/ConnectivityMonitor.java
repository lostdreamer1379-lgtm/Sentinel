package com.sentinel.core.health;

import com.sentinel.core.device.Device;
import com.sentinel.core.device.DeviceRepository;
import com.sentinel.core.device.DeviceStatus;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Objects;

/**
 * Marks devices offline when they miss their expected heartbeat window.
 *
 * <p>Framework-free, exactly like {@code DeviceManagementService} and
 * {@code TelemetryProcessingService} — this class contains the actual
 * decision logic ("has this device gone quiet for too long"), while the
 * recurring schedule that calls it (every N seconds) is infrastructure that
 * belongs in sentinel-backend's {@code ConnectivityMonitorScheduler},
 * following the same domain/infrastructure split as
 * {@code Simulation}/{@code SimulationRunner} from Phase 3.</p>
 *
 * <p>This is also the class that gives {@code DeviceDisconnectionScenario}
 * (Phase 3) somewhere to actually matter: a simulation running that
 * scenario stops generating telemetry after its warm-up ticks, which means
 * the device's {@code lastSeenAt} stops advancing, which is exactly the
 * condition {@link #sweep} detects.</p>
 */
public final class ConnectivityMonitor {

    /**
     * How long a device may go without a telemetry-driven heartbeat before
     * it is marked offline. Deliberately longer than
     * {@code DeviceHealthCalculator}'s 30-minute telemetry staleness
     * window: going offline is a stronger, more consequential claim (it
     * changes {@code DeviceStatus} itself, which other systems - commands,
     * future anomaly detection - key off of) than merely scoring lower on
     * one health factor, so it should trigger somewhat later, not at the
     * same threshold.
     */
    public static final Duration DEFAULT_HEARTBEAT_TIMEOUT = Duration.ofMinutes(2);

    private final DeviceRepository deviceRepository;
    private final Duration heartbeatTimeout;

    public ConnectivityMonitor(DeviceRepository deviceRepository) {
        this(deviceRepository, DEFAULT_HEARTBEAT_TIMEOUT);
    }

    public ConnectivityMonitor(DeviceRepository deviceRepository, Duration heartbeatTimeout) {
        this.deviceRepository = Objects.requireNonNull(deviceRepository, "deviceRepository must not be null");
        this.heartbeatTimeout = Objects.requireNonNull(heartbeatTimeout, "heartbeatTimeout must not be null");
    }

    /**
     * Checks every operationally active device and marks any that have
     * missed their heartbeat window offline. Returns the number of devices
     * actually transitioned, for logging/metrics by the caller — a device
     * that is already {@link DeviceStatus#OFFLINE} or whose last-seen time
     * is still within the window is left untouched (and does not count
     * toward the returned total), since {@code Device.markOffline()} is
     * already a no-op in the already-offline case but this avoids an
     * unnecessary repository write for every healthy device on every sweep.
     */
    public int sweep(Instant now) {
        List<Device> activeDevices = deviceRepository.findAllActive();
        int transitioned = 0;

        for (Device device : activeDevices) {
            if (device.status() != DeviceStatus.ONLINE) {
                // Only ONLINE devices can "go" offline due to a missed heartbeat; a PENDING
                // device has never connected in the first place (that is a different, already-
                // captured state, not a connectivity loss), and DISABLED/ARCHIVED are excluded by
                // findAllActive() already.
                continue;
            }

            boolean missedHeartbeat = device.lastSeenAt()
                    .map(lastSeen -> Duration.between(lastSeen, now).compareTo(heartbeatTimeout) > 0)
                    .orElse(true); // never seen at all despite being ONLINE should not happen, but treat as missed defensively

            if (missedHeartbeat) {
                device.markOffline();
                deviceRepository.save(device);
                transitioned++;
            }
        }

        return transitioned;
    }
}
