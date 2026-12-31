package com.sentinel.backend.telemetry;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Spring Data JPA repository for {@link TelemetryEventEntity}. Package-
 * private, same visibility discipline as {@code SpringDataDeviceRepository}
 * in the device package — only {@link JpaTelemetryRepositoryAdapter}
 * touches this interface.
 */
interface SpringDataTelemetryRepository extends JpaRepository<TelemetryEventEntity, UUID> {

    Page<TelemetryEventEntity> findAllByDeviceIdOrderByEventTimestampDesc(UUID deviceId, Pageable pageable);

    Page<TelemetryEventEntity> findAllBySensorIdOrderByEventTimestampDesc(UUID sensorId, Pageable pageable);

    Page<TelemetryEventEntity> findAllByOrderByEventTimestampDesc(Pageable pageable);

    List<TelemetryEventEntity> findTop1BySensorIdOrderByEventTimestampDesc(UUID sensorId);

    boolean existsByDeviceIdAndSensorIdAndEventTimestampAndSequenceNumber(
            UUID deviceId, UUID sensorId, Instant eventTimestamp, Long sequenceNumber);

    boolean existsByDeviceIdAndSensorIdAndEventTimestampAndSequenceNumberIsNull(
            UUID deviceId, UUID sensorId, Instant eventTimestamp);

    List<TelemetryEventEntity> findAllBySensorIdAndEventTimestampBetween(UUID sensorId, Instant windowStart, Instant windowEnd);
}
