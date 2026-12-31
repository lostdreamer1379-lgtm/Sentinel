package com.sentinel.core.simulation;

/**
 * Explicit lifecycle state of a {@link Simulation}, per the product
 * brief's Section 5.2 requirement to "Use explicit states" and "Validate
 * transitions." The allowed transitions are:
 *
 * <pre>
 * CREATED --start()--&gt; RUNNING
 * RUNNING --pause()--&gt; PAUSED
 * PAUSED  --resume()-&gt; RUNNING
 * RUNNING --stop()---&gt; STOPPED
 * PAUSED  --stop()---&gt; STOPPED
 * (any)   --fail()---&gt; FAILED
 * </pre>
 *
 * {@code STOPPED} and {@code FAILED} are terminal — a stopped or failed
 * simulation cannot be resumed; a new one must be created. This mirrors
 * {@code DeviceStatus.ARCHIVED} being terminal for the same reason: a
 * terminal state should require an explicit new object, not a surprising
 * resurrection of an old one.
 */
public enum SimulationStatus {
    CREATED,
    RUNNING,
    PAUSED,
    STOPPED,
    FAILED;

    public boolean isTerminal() {
        return this == STOPPED || this == FAILED;
    }

    public boolean isActive() {
        return this == RUNNING || this == PAUSED;
    }
}
