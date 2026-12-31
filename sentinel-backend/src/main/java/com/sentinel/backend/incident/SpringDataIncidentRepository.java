package com.sentinel.backend.incident;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

interface SpringDataIncidentRepository extends JpaRepository<IncidentEntity, UUID> {

    Optional<IncidentEntity> findByCorrelationKey(String correlationKey);

    List<IncidentEntity> findAllByOrderByCreatedAtDesc();

    long countByDeviceIdAndSeverityAndStatusNot(UUID deviceId, IncidentSeverityJpa severity, IncidentStatusJpa status);
}
