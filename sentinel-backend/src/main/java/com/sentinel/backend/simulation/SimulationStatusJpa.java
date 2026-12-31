package com.sentinel.backend.simulation;

/** Persistence-side mirror of {@code com.sentinel.core.simulation.SimulationStatus}. */
public enum SimulationStatusJpa {
    CREATED,
    RUNNING,
    PAUSED,
    STOPPED,
    FAILED
}
