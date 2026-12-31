package com.sentinel.backend.incident;

import com.sentinel.core.device.DeviceId;
import com.sentinel.core.incident.Incident;
import com.sentinel.core.incident.IncidentId;
import com.sentinel.core.incident.IncidentQuery;
import com.sentinel.core.incident.IncidentRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
class JpaIncidentRepositoryAdapter implements IncidentRepository {

    private final SpringDataIncidentRepository repository;
    private final IncidentMapper mapper;

    JpaIncidentRepositoryAdapter(SpringDataIncidentRepository repository, IncidentMapper mapper) {
        this.repository = repository;
        this.mapper = mapper;
    }

    @Override
    public Incident save(Incident incident) {
        return mapper.toDomain(repository.save(mapper.toEntity(incident)));
    }

    @Override
    public Optional<Incident> findById(IncidentId id) {
        return repository.findById(id.value()).map(mapper::toDomain);
    }

    @Override
    public Optional<Incident> findByCorrelationKey(String correlationKey) {
        return repository.findByCorrelationKey(correlationKey).map(mapper::toDomain);
    }

    @Override
    public List<Incident> findAll(IncidentQuery query) {
        return repository.findAllByOrderByCreatedAtDesc().stream().map(mapper::toDomain)
                .filter(incident -> query.deviceId() == null || incident.deviceId().equals(query.deviceId()))
                .filter(incident -> query.severity() == null || incident.severity() == query.severity())
                .filter(incident -> query.status() == null || incident.status() == query.status())
                .toList();
    }

    @Override
    public long countActiveCriticalByDevice(DeviceId deviceId) {
        return repository.countByDeviceIdAndSeverityAndStatusNot(deviceId.value(),
                IncidentSeverityJpa.CRITICAL, IncidentStatusJpa.RESOLVED);
    }

    @Override
    public void deleteAll() {
        repository.deleteAllInBatch();
    }
}
