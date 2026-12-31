package com.sentinel.core.incident;

import com.sentinel.core.device.DeviceId;

import java.util.List;
import java.util.Optional;

public interface IncidentRepository {

    Incident save(Incident incident);

    Optional<Incident> findById(IncidentId id);

    Optional<Incident> findByCorrelationKey(String correlationKey);

    List<Incident> findAll(IncidentQuery query);

    long countActiveCriticalByDevice(DeviceId deviceId);

    void deleteAll();
}
