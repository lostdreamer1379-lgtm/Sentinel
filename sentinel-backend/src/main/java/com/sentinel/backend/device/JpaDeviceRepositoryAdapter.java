package com.sentinel.backend.device;

import com.sentinel.core.device.Device;
import com.sentinel.core.device.DeviceId;
import com.sentinel.core.device.DeviceRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/**
 * Adapter implementing sentinel-core's {@link DeviceRepository} port on top
 * of Spring Data JPA.
 *
 * <p>This is the Repository Pattern / Adapter Pattern made concrete: the
 * domain (via {@code DeviceManagementService}) depends on the
 * {@link DeviceRepository} interface, never on this class or on
 * {@link SpringDataDeviceRepository} directly. Swapping persistence
 * technology — a different database, a caching layer in front of
 * Postgres — means writing a new class implementing this same interface;
 * nothing in sentinel-core would change.</p>
 */
@Repository
class JpaDeviceRepositoryAdapter implements DeviceRepository {

    private final SpringDataDeviceRepository jpaRepository;
    private final DeviceMapper mapper;

    JpaDeviceRepositoryAdapter(SpringDataDeviceRepository jpaRepository, DeviceMapper mapper) {
        this.jpaRepository = jpaRepository;
        this.mapper = mapper;
    }

    @Override
    public Device save(Device device) {
        DeviceEntity saved = jpaRepository.save(mapper.toEntity(device));
        return mapper.toDomain(saved);
    }

    @Override
    public Optional<Device> findById(DeviceId id) {
        return jpaRepository.findById(id.value()).map(mapper::toDomain);
    }

    @Override
    public List<Device> findAll() {
        return jpaRepository.findAll().stream().map(mapper::toDomain).toList();
    }

    @Override
    public List<Device> findAllActive() {
        List<DeviceStatusJpa> activeStatuses = List.of(
                DeviceStatusJpa.PENDING, DeviceStatusJpa.ONLINE, DeviceStatusJpa.OFFLINE);
        return jpaRepository.findAllByStatusIn(activeStatuses).stream().map(mapper::toDomain).toList();
    }

    @Override
    public boolean existsByNameIgnoreCase(String name) {
        return jpaRepository.existsByNameIgnoreCase(name);
    }

    @Override
    public void deleteById(DeviceId id) {
        jpaRepository.deleteById(id.value());
    }
}
