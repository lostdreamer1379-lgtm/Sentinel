package com.sentinel.core.simulation;

import com.sentinel.core.device.DeviceId;

import java.util.List;
import java.util.Optional;

/** Persistence port for {@link Simulation}. Same rationale as {@code DeviceRepository}. */
public interface SimulationRepository {

    Simulation save(Simulation simulation);

    Optional<Simulation> findById(SimulationId id);

    List<Simulation> findAll();

    List<Simulation> findByDeviceId(DeviceId deviceId);

    /** Simulations in RUNNING or PAUSED state — used to resume scheduling after an application restart. */
    List<Simulation> findActive();
}
