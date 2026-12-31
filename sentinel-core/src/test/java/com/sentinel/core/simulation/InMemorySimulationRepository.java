package com.sentinel.core.simulation;

import com.sentinel.core.device.DeviceId;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** Hand-rolled in-memory fake for {@link SimulationRepository}, used only in tests. */
final class InMemorySimulationRepository implements SimulationRepository {

    private final Map<SimulationId, Simulation> store = new LinkedHashMap<>();

    @Override
    public Simulation save(Simulation simulation) {
        store.put(simulation.id(), simulation);
        return simulation;
    }

    @Override
    public Optional<Simulation> findById(SimulationId id) {
        return Optional.ofNullable(store.get(id));
    }

    @Override
    public List<Simulation> findAll() {
        return new ArrayList<>(store.values());
    }

    @Override
    public List<Simulation> findByDeviceId(DeviceId deviceId) {
        return store.values().stream().filter(s -> s.deviceId().equals(deviceId)).toList();
    }

    @Override
    public List<Simulation> findActive() {
        return store.values().stream().filter(s -> s.status().isActive()).toList();
    }

    @Override
    public void deleteById(SimulationId id) {
        store.remove(id);
    }

    @Override
    public void clearPast() {
        store.values().removeIf(simulation -> simulation.status() != SimulationStatus.RUNNING
                && simulation.status() != SimulationStatus.PAUSED);
    }
}
