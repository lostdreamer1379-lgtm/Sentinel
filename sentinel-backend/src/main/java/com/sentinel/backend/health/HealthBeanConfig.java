package com.sentinel.backend.health;

import com.sentinel.core.anomaly.AnomalyRepository;
import com.sentinel.core.device.DeviceRepository;
import com.sentinel.core.health.ConnectivityMonitor;
import com.sentinel.core.health.DeviceHealthCalculator;
import com.sentinel.core.health.DeviceMonitoringService;
import com.sentinel.core.incident.IncidentRepository;
import com.sentinel.core.telemetry.TelemetryRepository;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * Wires the framework-free health-package classes as Spring beans, exactly
 * as {@code SimulationBeanConfig} wires the simulation package's.
 * {@code @EnableScheduling} is declared here (rather than on the main
 * application class) to keep "this application uses @Scheduled" co-located
 * with the one scheduled task that actually exists.
 */
@Configuration
@EnableScheduling
public class HealthBeanConfig {

    @Bean
    public DeviceHealthCalculator deviceHealthCalculator() {
        return new DeviceHealthCalculator();
    }

    @Bean
    public DeviceMonitoringService deviceMonitoringService(DeviceRepository deviceRepository,
                                                              TelemetryRepository telemetryRepository,
                                                              DeviceHealthCalculator deviceHealthCalculator,
                                                              AnomalyRepository anomalyRepository,
                                                              IncidentRepository incidentRepository) {
        return new DeviceMonitoringService(deviceRepository, telemetryRepository, deviceHealthCalculator,
                anomalyRepository, incidentRepository);
    }

    @Bean
    public ConnectivityMonitor connectivityMonitor(DeviceRepository deviceRepository) {
        return new ConnectivityMonitor(deviceRepository);
    }
}
