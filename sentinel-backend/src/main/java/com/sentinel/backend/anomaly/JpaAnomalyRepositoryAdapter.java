package com.sentinel.backend.anomaly;

import com.sentinel.core.anomaly.Anomaly;
import com.sentinel.core.anomaly.AnomalyId;
import com.sentinel.core.anomaly.AnomalyQuery;
import com.sentinel.core.anomaly.AnomalyRepository;
import com.sentinel.core.device.DeviceId;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
class JpaAnomalyRepositoryAdapter implements AnomalyRepository {

    private final SpringDataAnomalyRepository repository;
    private final AnomalyMapper mapper;

    JpaAnomalyRepositoryAdapter(SpringDataAnomalyRepository repository, AnomalyMapper mapper) {
        this.repository = repository;
        this.mapper = mapper;
    }

    @Override
    public Anomaly save(Anomaly anomaly) {
        return mapper.toDomain(repository.save(mapper.toEntity(anomaly)));
    }

    @Override
    public Optional<Anomaly> findById(AnomalyId id) {
        return repository.findById(id.value()).map(mapper::toDomain);
    }

    @Override
    public Optional<Anomaly> findActiveByCorrelationKey(String correlationKey) {
        return repository.findFirstByCorrelationKeyAndActiveTrue(correlationKey).map(mapper::toDomain);
    }

    @Override
    public List<Anomaly> findAll(AnomalyQuery query) {
        return repository.findAllByOrderByLastDetectedAtDesc().stream()
                .map(mapper::toDomain)
                .filter(anomaly -> query.deviceId() == null || anomaly.deviceId().equals(query.deviceId()))
                .filter(anomaly -> query.severity() == null || anomaly.severity() == query.severity())
                .filter(anomaly -> query.active() == null || anomaly.active() == query.active())
                .toList();
    }

    @Override
    public List<Anomaly> findActiveByDevice(DeviceId deviceId) {
        return repository.findAllByOrderByLastDetectedAtDesc().stream()
                .map(mapper::toDomain)
                .filter(Anomaly::active)
                .filter(anomaly -> anomaly.deviceId().equals(deviceId))
                .toList();
    }
}
