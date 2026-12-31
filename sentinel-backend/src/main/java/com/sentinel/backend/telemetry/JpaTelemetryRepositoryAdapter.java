package com.sentinel.backend.telemetry;

import com.sentinel.core.sensor.SensorId;
import com.sentinel.core.telemetry.TelemetryAggregate;
import com.sentinel.core.telemetry.TelemetryEvent;
import com.sentinel.core.telemetry.TelemetryPage;
import com.sentinel.core.telemetry.TelemetryQuery;
import com.sentinel.core.telemetry.TelemetryRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

/**
 * Adapter implementing sentinel-core's {@link TelemetryRepository} port on
 * top of Spring Data JPA. Same Adapter Pattern as
 * {@code JpaDeviceRepositoryAdapter} in the device package.
 */
@Repository
class JpaTelemetryRepositoryAdapter implements TelemetryRepository {

    private final SpringDataTelemetryRepository jpaRepository;
    private final TelemetryEventMapper mapper;

    JpaTelemetryRepositoryAdapter(SpringDataTelemetryRepository jpaRepository, TelemetryEventMapper mapper) {
        this.jpaRepository = jpaRepository;
        this.mapper = mapper;
    }

    @Override
    public TelemetryEvent save(TelemetryEvent event) {
        TelemetryEventEntity saved = jpaRepository.save(mapper.toEntity(event));
        return mapper.toDomain(saved);
    }

    @Override
    public TelemetryPage query(TelemetryQuery query) {
        PageRequest pageable = PageRequest.of(query.page(), query.pageSize());
        Page<TelemetryEventEntity> page;
        if (query.deviceId() != null) {
            page = jpaRepository.findAllByDeviceIdOrderByEventTimestampDesc(query.deviceId().value(), pageable);
        } else if (query.sensorId() != null) {
            page = jpaRepository.findAllBySensorIdOrderByEventTimestampDesc(query.sensorId().value(), pageable);
        } else {
            page = jpaRepository.findAllByOrderByEventTimestampDesc(pageable);
        }
        List<TelemetryEvent> events = page.getContent().stream().map(mapper::toDomain).toList();
        return new TelemetryPage(events, page.getTotalElements(), query.page(), query.pageSize());
    }

    @Override
    public Optional<TelemetryEvent> findLatestForSensor(SensorId sensorId) {
        return jpaRepository.findTop1BySensorIdOrderByEventTimestampDesc(sensorId.value())
                .stream().findFirst().map(mapper::toDomain);
    }

    @Override
    public boolean existsDuplicate(TelemetryEvent candidate) {
        if (candidate.sequenceNumber().isPresent()) {
            return jpaRepository.existsByDeviceIdAndSensorIdAndEventTimestampAndSequenceNumber(
                    candidate.deviceId().value(), candidate.sensorId().value(), candidate.eventTimestamp(),
                    candidate.sequenceNumber().getAsLong());
        }
        return jpaRepository.existsByDeviceIdAndSensorIdAndEventTimestampAndSequenceNumberIsNull(
                candidate.deviceId().value(), candidate.sensorId().value(), candidate.eventTimestamp());
    }

    @Override
    public TelemetryAggregate aggregate(SensorId sensorId, Instant windowStart, Instant windowEnd) {
        List<TelemetryEventEntity> inWindow = jpaRepository.findAllBySensorIdAndEventTimestampBetween(
                sensorId.value(), windowStart, windowEnd);

        if (inWindow.isEmpty()) {
            return TelemetryAggregate.empty(sensorId, windowStart, windowEnd);
        }

        // Computed in application code rather than a native/JPQL aggregate query: at this
        // project's scale (a simulated fleet, not a production IoT deployment with millions of
        // rows) a straightforward min/max/avg over an already-indexed, time-bounded result set is
        // simpler to keep correct and consistent with the in-memory test fake's implementation
        // (InMemoryTelemetryRepository.aggregate) than introducing a separate JPQL aggregate
        // query that could silently drift from it. Revisit if telemetry volume ever makes this a
        // real bottleneck - the index on (sensor_id, event_timestamp) is exactly what a
        // database-side aggregate query would also need, so switching later is a self-contained
        // change to this one method.
        double min = inWindow.stream().mapToDouble(TelemetryEventEntity::getValue).min().orElseThrow();
        double max = inWindow.stream().mapToDouble(TelemetryEventEntity::getValue).max().orElseThrow();
        double avg = inWindow.stream().mapToDouble(TelemetryEventEntity::getValue).average().orElseThrow();

        return new TelemetryAggregate(sensorId, windowStart, windowEnd, inWindow.size(), min, max, avg);
    }
}
