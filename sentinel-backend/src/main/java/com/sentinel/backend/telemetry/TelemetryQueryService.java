package com.sentinel.backend.telemetry;

import com.sentinel.core.sensor.SensorId;
import com.sentinel.core.telemetry.TelemetryAggregate;
import com.sentinel.core.telemetry.TelemetryPage;
import com.sentinel.core.telemetry.TelemetryQuery;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

/**
 * Read-only Spring service exposing telemetry queries to the web layer.
 * Unlike device/simulation management, telemetry has no write-side
 * orchestration logic worth keeping framework-free (there is no
 * "TelemetryManagementService" — writes happen exclusively through
 * {@code TelemetryProcessingService}, called by the simulation runner),
 * so this class is intentionally the entire Spring-facing surface for
 * telemetry queries, with no separate framework-free counterpart to wrap.
 */
@Service
class TelemetryQueryService {

    private final JpaTelemetryRepositoryAdapter repository;

    TelemetryQueryService(JpaTelemetryRepositoryAdapter repository) {
        this.repository = repository;
    }

    @Transactional(readOnly = true)
    public TelemetryPage query(TelemetryQuery query) {
        return repository.query(query);
    }

    @Transactional(readOnly = true)
    public TelemetryAggregate aggregate(SensorId sensorId, Instant windowStart, Instant windowEnd) {
        return repository.aggregate(sensorId, windowStart, windowEnd);
    }
}
