package com.sentinel.core.device;

import java.util.List;
import java.util.Optional;

/**
 * Persistence port for {@link Device} aggregates.
 *
 * <p>This is the Repository Pattern applied at the domain/infrastructure
 * boundary: sentinel-core defines <em>what</em> persistence operations the
 * domain needs, and sentinel-backend provides <em>how</em> (a Spring Data
 * JPA adapter, introduced in Phase 2). Application services in the backend
 * depend on this interface, not on the JPA implementation, which is what
 * "dependency inversion" (Section 2.2) means concretely: the high-level
 * policy (domain logic) does not depend on the low-level detail
 * (Hibernate); both depend on this abstraction.</p>
 *
 * <p>Deliberately not named {@code DeviceDao} or similar — a repository in
 * DDD terms works with whole aggregates (a {@code Device} together with its
 * {@code Sensor}s), not individual rows, which is why there is no separate
 * {@code SensorRepository}: sensors are only reachable through their owning
 * device.</p>
 */
public interface DeviceRepository {

    Device save(Device device);

    Optional<Device> findById(DeviceId id);

    List<Device> findAll();

    /** Returns devices whose {@link DeviceStatus#isOperationallyActive()} is true. */
    List<Device> findAllActive();

    boolean existsByNameIgnoreCase(String name);

    void deleteById(DeviceId id);
}
