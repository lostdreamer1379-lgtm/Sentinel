package com.sentinel.backend.simulation;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

/** Spring Data JPA repository for {@link SimulationEntity}. Package-private, same discipline as the device/telemetry packages. */
interface SpringDataSimulationRepository extends JpaRepository<SimulationEntity, UUID> {

    List<SimulationEntity> findAllByDeviceId(UUID deviceId);

    List<SimulationEntity> findAllByStatusIn(List<SimulationStatusJpa> statuses);

    void deleteAllByStatusIn(List<SimulationStatusJpa> statuses);
}
