package com.sentinel.backend.anomaly;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

interface SpringDataAnomalyRepository extends JpaRepository<AnomalyEntity, UUID> {

    Optional<AnomalyEntity> findFirstByCorrelationKeyAndActiveTrue(String correlationKey);

    List<AnomalyEntity> findAllByOrderByLastDetectedAtDesc();
}
