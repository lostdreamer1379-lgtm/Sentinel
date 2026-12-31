package com.sentinel.core.device;

/**
 * Operational status of a {@link Device}.
 *
 * <p>This is distinct from device <em>health</em> (a calculated score) and
 * from a {@code Simulation}'s lifecycle state (introduced in Phase 3). Status
 * answers one narrow question: "is this device currently part of fleet
 * operations, and if so, is it reachable?" It is derived from connectivity
 * signals (last-seen timestamps, heartbeat) rather than set arbitrarily by
 * a user, except for {@link #DISABLED} and {@link #ARCHIVED} which are
 * explicit operator actions.</p>
 */
public enum DeviceStatus {

    /** Device is registered but has never reported telemetry. */
    PENDING,

    /** Device has reported telemetry within the expected heartbeat window. */
    ONLINE,

    /** Device has missed its expected heartbeat window. */
    OFFLINE,

    /** Device has been explicitly disabled by an operator; it will not be monitored. */
    DISABLED,

    /** Device has been archived; retained for historical records but excluded from active views. */
    ARCHIVED;

    /**
     * Whether a device in this status should be considered for active
     * monitoring, alerting and simulation. Disabled and archived devices are
     * intentionally excluded so that an operator can take a noisy or
     * decommissioned device out of the operational picture without deleting
     * its history.
     */
    public boolean isOperationallyActive() {
        return this == PENDING || this == ONLINE || this == OFFLINE;
    }
}
