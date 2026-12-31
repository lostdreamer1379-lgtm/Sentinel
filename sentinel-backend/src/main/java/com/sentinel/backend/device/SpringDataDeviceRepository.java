package com.sentinel.backend.device;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

/**
 * Spring Data JPA repository for {@link DeviceEntity}. This interface is
 * intentionally invisible to sentinel-core and to application services —
 * {@code DeviceManagementService} depends only on
 * {@code com.sentinel.core.device.DeviceRepository}, the domain port.
 * {@link JpaDeviceRepositoryAdapter} is the only class that touches this
 * interface, translating between it and the domain port.
 */
interface SpringDataDeviceRepository extends JpaRepository<DeviceEntity, UUID> {

    boolean existsByNameIgnoreCase(String name);

    List<DeviceEntity> findAllByStatusIn(List<DeviceStatusJpa> statuses);
}
