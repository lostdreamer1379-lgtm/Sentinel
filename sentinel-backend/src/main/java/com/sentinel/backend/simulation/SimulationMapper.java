package com.sentinel.backend.simulation;

import com.sentinel.core.device.DeviceId;
import com.sentinel.core.simulation.ScenarioType;
import com.sentinel.core.simulation.Simulation;
import com.sentinel.core.simulation.SimulationId;
import com.sentinel.core.simulation.SimulationStatus;
import org.springframework.stereotype.Component;

import java.time.Duration;

/** Converts between the domain {@code Simulation} and {@link SimulationEntity}. See device package's DeviceMapper for rationale. */
@Component
class SimulationMapper {

    Simulation toDomain(SimulationEntity entity) {
        return Simulation.reconstruct(
                new SimulationId(entity.getId()),
                new DeviceId(entity.getDeviceId()),
                toDomainScenarioType(entity.getScenarioType()),
                toDomainStatus(entity.getStatus()),
                Duration.ofMillis(entity.getIntervalMillis()),
                entity.getCreatedAt(),
                entity.getStartedAt(),
                entity.getStoppedAt(),
                entity.getGeneratedCount(),
                entity.getProcessedCount(),
                entity.getFailedCount(),
                entity.getRandomSeed());
    }

    SimulationEntity toEntity(Simulation simulation) {
        return new SimulationEntity(
                simulation.id().value(),
                simulation.deviceId().value(),
                toJpaScenarioType(simulation.scenarioType()),
                toJpaStatus(simulation.status()),
                simulation.interval().toMillis(),
                simulation.createdAt(),
                simulation.startedAt().orElse(null),
                simulation.stoppedAt().orElse(null),
                simulation.generatedCount(),
                simulation.processedCount(),
                simulation.failedCount(),
                simulation.randomSeed().orElse(null));
    }

    private SimulationStatus toDomainStatus(SimulationStatusJpa status) {
        return switch (status) {
            case CREATED -> SimulationStatus.CREATED;
            case RUNNING -> SimulationStatus.RUNNING;
            case PAUSED -> SimulationStatus.PAUSED;
            case STOPPED -> SimulationStatus.STOPPED;
            case FAILED -> SimulationStatus.FAILED;
        };
    }

    private SimulationStatusJpa toJpaStatus(SimulationStatus status) {
        return switch (status) {
            case CREATED -> SimulationStatusJpa.CREATED;
            case RUNNING -> SimulationStatusJpa.RUNNING;
            case PAUSED -> SimulationStatusJpa.PAUSED;
            case STOPPED -> SimulationStatusJpa.STOPPED;
            case FAILED -> SimulationStatusJpa.FAILED;
        };
    }

    private ScenarioType toDomainScenarioType(ScenarioTypeJpa type) {
        return switch (type) {
            case NORMAL_OPERATION -> ScenarioType.NORMAL_OPERATION;
            case TEMPERATURE_SPIKE -> ScenarioType.TEMPERATURE_SPIKE;
            case BATTERY_DRAIN -> ScenarioType.BATTERY_DRAIN;
            case DEVICE_DISCONNECTION -> ScenarioType.DEVICE_DISCONNECTION;
            case VOLTAGE_INSTABILITY -> ScenarioType.VOLTAGE_INSTABILITY;
            case SENSOR_MALFUNCTION -> ScenarioType.SENSOR_MALFUNCTION;
            case HIGH_FREQUENCY_TELEMETRY -> ScenarioType.HIGH_FREQUENCY_TELEMETRY;
            case RECOVERY -> ScenarioType.RECOVERY;
        };
    }

    private ScenarioTypeJpa toJpaScenarioType(ScenarioType type) {
        return switch (type) {
            case NORMAL_OPERATION -> ScenarioTypeJpa.NORMAL_OPERATION;
            case TEMPERATURE_SPIKE -> ScenarioTypeJpa.TEMPERATURE_SPIKE;
            case BATTERY_DRAIN -> ScenarioTypeJpa.BATTERY_DRAIN;
            case DEVICE_DISCONNECTION -> ScenarioTypeJpa.DEVICE_DISCONNECTION;
            case VOLTAGE_INSTABILITY -> ScenarioTypeJpa.VOLTAGE_INSTABILITY;
            case SENSOR_MALFUNCTION -> ScenarioTypeJpa.SENSOR_MALFUNCTION;
            case HIGH_FREQUENCY_TELEMETRY -> ScenarioTypeJpa.HIGH_FREQUENCY_TELEMETRY;
            case RECOVERY -> ScenarioTypeJpa.RECOVERY;
        };
    }
}
