package com.sentinel.core.device;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Hand-rolled in-memory fake implementing the {@link DeviceRepository} port,
 * used only in tests. This is exactly the payoff of keeping
 * {@code DeviceManagementService} dependent on an interface rather than a
 * concrete Spring Data JPA repository: {@code DeviceManagementServiceTest}
 * can exercise real orchestration logic (uniqueness checks, not-found
 * translation) against this fake with no database, no Spring context, and
 * millisecond-fast tests.
 */
final class InMemoryDeviceRepository implements DeviceRepository {

    private final Map<DeviceId, Device> store = new LinkedHashMap<>();

    @Override
    public Device save(Device device) {
        store.put(device.id(), device);
        return device;
    }

    @Override
    public Optional<Device> findById(DeviceId id) {
        return Optional.ofNullable(store.get(id));
    }

    @Override
    public List<Device> findAll() {
        return new ArrayList<>(store.values());
    }

    @Override
    public List<Device> findAllActive() {
        return store.values().stream()
                .filter(d -> d.status().isOperationallyActive())
                .toList();
    }

    @Override
    public boolean existsByNameIgnoreCase(String name) {
        return store.values().stream().anyMatch(d -> d.name().equalsIgnoreCase(name));
    }

    @Override
    public void deleteById(DeviceId id) {
        store.remove(id);
    }
}
