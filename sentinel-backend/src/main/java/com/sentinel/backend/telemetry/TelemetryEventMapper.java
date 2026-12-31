package com.sentinel.backend.telemetry;

import com.sentinel.core.device.DeviceId;
import com.sentinel.core.sensor.SensorId;
import com.sentinel.core.telemetry.TelemetryEvent;
import com.sentinel.core.telemetry.TelemetryEventId;
import com.sentinel.core.telemetry.TelemetrySource;
import com.sentinel.core.simulation.SimulationId;
import org.springframework.stereotype.Component;

/** Converts between the domain {@code TelemetryEvent} and {@link TelemetryEventEntity}. See device package's DeviceMapper for rationale. */
@Component
class TelemetryEventMapper {

    TelemetryEvent toDomain(TelemetryEventEntity entity) {
        return TelemetryEvent.reconstruct(
                new TelemetryEventId(entity.getId()),
                new DeviceId(entity.getDeviceId()),
                new SensorId(entity.getSensorId()),
                entity.getValue(),
                entity.getUnit(),
                entity.getEventTimestamp(),
                entity.getReceivedAt(),
                entity.getSequenceNumber(),
                toDomainSource(entity.getSource()),
                entity.getSimulationId() == null ? null : new SimulationId(entity.getSimulationId()));
    }

    TelemetryEventEntity toEntity(TelemetryEvent event) {
        return new TelemetryEventEntity(
                event.id().value(),
                event.deviceId().value(),
                event.sensorId().value(),
                event.value(),
                event.unit(),
                event.eventTimestamp(),
                event.receivedAt(),
                event.sequenceNumber().isPresent() ? event.sequenceNumber().getAsLong() : null,
                toJpaSource(event.source()),
                event.simulationId().map(SimulationId::value).orElse(null));
    }

    private TelemetrySource toDomainSource(TelemetrySourceJpa source) {
        return switch (source) {
            case SIMULATOR -> TelemetrySource.SIMULATOR;
            case DEVICE -> TelemetrySource.DEVICE;
        };
    }

    private TelemetrySourceJpa toJpaSource(TelemetrySource source) {
        return switch (source) {
            case SIMULATOR -> TelemetrySourceJpa.SIMULATOR;
            case DEVICE -> TelemetrySourceJpa.DEVICE;
        };
    }
}
