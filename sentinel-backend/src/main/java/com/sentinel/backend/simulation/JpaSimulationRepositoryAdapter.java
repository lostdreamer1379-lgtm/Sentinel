package com.sentinel.backend.simulation;

import com.sentinel.core.device.DeviceId;
import com.sentinel.core.simulation.Simulation;
import com.sentinel.core.simulation.SimulationId;
import com.sentinel.core.simulation.SimulationRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/** Adapter implementing sentinel-core's {@link SimulationRepository} port on Spring Data JPA. Same Adapter Pattern as the device/telemetry packages. */
@Repository
class JpaSimulationRepositoryAdapter implements SimulationRepository {

    private final SpringDataSimulationRepository jpaRepository;
    private final SimulationMapper mapper;

    JpaSimulationRepositoryAdapter(SpringDataSimulationRepository jpaRepository, SimulationMapper mapper) {
        this.jpaRepository = jpaRepository;
        this.mapper = mapper;
    }

    @Override
    public Simulation save(Simulation simulation) {
        SimulationEntity saved = jpaRepository.save(mapper.toEntity(simulation));
        return mapper.toDomain(saved);
    }

    @Override
    public Optional<Simulation> findById(SimulationId id) {
        return jpaRepository.findById(id.value()).map(mapper::toDomain);
    }

    @Override
    public List<Simulation> findAll() {
        return jpaRepository.findAll().stream().map(mapper::toDomain).toList();
    }

    @Override
    public List<Simulation> findByDeviceId(DeviceId deviceId) {
        return jpaRepository.findAllByDeviceId(deviceId.value()).stream().map(mapper::toDomain).toList();
    }

    @Override
    public List<Simulation> findActive() {
        return jpaRepository.findAllByStatusIn(List.of(SimulationStatusJpa.RUNNING, SimulationStatusJpa.PAUSED))
                .stream().map(mapper::toDomain).toList();
    }

    @Override
    public void deleteById(SimulationId id) {
        jpaRepository.deleteById(id.value());
    }

    @Override
    public void clearPast() {
        jpaRepository.deleteAllByStatusIn(List.of(SimulationStatusJpa.CREATED,
                SimulationStatusJpa.STOPPED, SimulationStatusJpa.FAILED));
    }
}
