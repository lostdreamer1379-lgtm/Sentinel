package com.sentinel.backend.anomaly;

import com.sentinel.core.anomaly.AnomalyDetectionService;
import com.sentinel.core.anomaly.AnomalyRepository;
import com.sentinel.core.device.DeviceRepository;
import com.sentinel.core.incident.IncidentManagementService;
import com.sentinel.core.incident.IncidentRepository;
import com.sentinel.core.telemetry.TelemetryRepository;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class AnomalyBeanConfig {

    @Bean
    public IncidentManagementService incidentManagementService(IncidentRepository repository) {
        return new IncidentManagementService(repository);
    }

    @Bean
    public AnomalyDetectionService anomalyDetectionService(DeviceRepository devices,
                                                            TelemetryRepository telemetry,
                                                            AnomalyRepository anomalies,
                                                            IncidentManagementService incidents,
                                                            AnomalyDetectionProperties properties,
                                                            AnomalyIncidentScheduler incidentScheduler) {
        return new AnomalyDetectionService(devices, telemetry, anomalies, incidents, properties.toConfig(),
                incidentScheduler);
    }
}
