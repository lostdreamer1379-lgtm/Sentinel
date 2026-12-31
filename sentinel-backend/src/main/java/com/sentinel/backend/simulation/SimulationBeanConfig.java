package com.sentinel.backend.simulation;

import com.sentinel.core.device.DeviceRepository;
import com.sentinel.core.anomaly.AnomalyDetectionService;
import com.sentinel.core.simulation.SimulationManagementService;
import com.sentinel.core.telemetry.TelemetryProcessingService;
import com.sentinel.core.telemetry.TelemetryRepository;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Wires the framework-free {@link SimulationManagementService} and
 * {@link TelemetryProcessingService} as Spring beans, exactly as
 * {@code TransactionalDeviceManagementService} wires
 * {@code DeviceManagementService} in the device package — see that class's
 * Javadoc for the full rationale (transaction boundaries are an
 * infrastructure concern applied here, in sentinel-backend, never inside
 * the framework-free services themselves).
 *
 * <p>Spring autowires {@link DeviceRepository} and {@link TelemetryRepository}
 * here by their domain port interface type, not by the concrete adapter
 * class: {@code JpaDeviceRepositoryAdapter} (device package) and
 * {@code JpaTelemetryRepositoryAdapter} (telemetry package) are both
 * {@code @Repository}-annotated beans implementing these interfaces, so
 * Spring's component scan finds and injects them here without this
 * configuration ever needing to reference those package-private classes
 * directly — the port interface is the only contract this class depends
 * on, exactly as sentinel-core's own services do.</p>
 */
@Configuration
public class SimulationBeanConfig {

    @Bean
    public SimulationManagementService simulationManagementService(
            JpaSimulationRepositoryAdapter simulationRepositoryAdapter,
            DeviceRepository deviceRepository) {
        return new SimulationManagementService(simulationRepositoryAdapter, deviceRepository);
    }

    @Bean
    public TelemetryProcessingService telemetryProcessingService(
            DeviceRepository deviceRepository,
            TelemetryRepository telemetryRepository,
            AnomalyDetectionService anomalyDetectionService) {
        return new TelemetryProcessingService(deviceRepository, telemetryRepository, anomalyDetectionService);
    }
}
