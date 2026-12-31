package com.sentinel.core.health;

import com.sentinel.core.anomaly.AnomalyRepository;
import com.sentinel.core.device.Device;
import com.sentinel.core.device.DeviceId;
import com.sentinel.core.device.DeviceRepository;
import com.sentinel.core.exception.EntityNotFoundException;
import com.sentinel.core.incident.IncidentRepository;
import com.sentinel.core.sensor.SensorId;
import com.sentinel.core.telemetry.TelemetryEvent;
import com.sentinel.core.telemetry.TelemetryRepository;

import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Application service orchestrating device health queries — the same
 * framework-free shape as {@code DeviceManagementService} and
 * {@code SimulationManagementService}: depends only on repository ports,
 * no Spring/JPA.
 *
 * <p>This is the class that assembles {@link DeviceHealthCalculator}'s
 * required {@code Map<SensorId, TelemetryEvent>} input by querying
 * {@link TelemetryRepository#findLatestForSensor} once per sensor — the
 * calculator itself stays free of repository access (and therefore
 * trivially testable without any fakes at all, just plain objects), while
 * this service is where "go fetch what the calculator needs" lives.</p>
 */
public final class DeviceMonitoringService {

    private final DeviceRepository deviceRepository;
    private final TelemetryRepository telemetryRepository;
    private final DeviceHealthCalculator healthCalculator;
    private final AnomalyRepository anomalyRepository;
    private final IncidentRepository incidentRepository;

    public DeviceMonitoringService(DeviceRepository deviceRepository, TelemetryRepository telemetryRepository,
                                    DeviceHealthCalculator healthCalculator,
                                    AnomalyRepository anomalyRepository,
                                    IncidentRepository incidentRepository) {
        this.deviceRepository = Objects.requireNonNull(deviceRepository, "deviceRepository must not be null");
        this.telemetryRepository = Objects.requireNonNull(telemetryRepository, "telemetryRepository must not be null");
        this.healthCalculator = Objects.requireNonNull(healthCalculator, "healthCalculator must not be null");
        this.anomalyRepository = Objects.requireNonNull(anomalyRepository, "anomalyRepository must not be null");
        this.incidentRepository = Objects.requireNonNull(incidentRepository, "incidentRepository must not be null");
    }

    public DeviceHealth getDeviceHealth(DeviceId deviceId, Instant now) {
        Device device = deviceRepository.findById(deviceId)
                .orElseThrow(() -> new EntityNotFoundException("Device", deviceId));
        Map<SensorId, TelemetryEvent> latestPerSensor = latestEventsFor(device);
        return calculateHealth(device, latestPerSensor, now);
    }

    /**
     * Health for every operationally active device — the input the
     * dashboard's fleet-wide health distribution view needs. Archived and
     * disabled devices are excluded, same as every other "active devices"
     * view in the system.
     */
    public List<DeviceHealth> getFleetHealth(Instant now) {
        return deviceRepository.findAllActive().stream()
                .map(device -> calculateHealth(device, latestEventsFor(device), now))
                .toList();
    }

    /**
     * Connectivity status counts across every operationally active device
     * — live counts derived from each device's actual {@code DeviceStatus}
     * at query time, never hardcoded or estimated (product brief Section
     * 15: "Never hardcode device statistics"). This is a separate query
     * from {@link #getFleetHealth} rather than folding status into
     * {@code DeviceHealth} itself, because a health factor's point value
     * is a score, not a status code — conflating the two would mean
     * re-deriving a device's connectivity status by reading a "Connectivity"
     * factor's point total (40 vs 20 vs 0), which is exactly the kind of
     * fragile, implicit coupling the health factors are meant to avoid.
     */
    public FleetStatusCounts getFleetStatusCounts() {
        List<Device> activeDevices = deviceRepository.findAllActive();
        int online = 0;
        int offline = 0;
        int pending = 0;
        for (Device device : activeDevices) {
            switch (device.status()) {
                case ONLINE -> online++;
                case OFFLINE -> offline++;
                case PENDING -> pending++;
                default -> { /* DISABLED/ARCHIVED are already excluded by findAllActive() */ }
            }
        }
        return new FleetStatusCounts(activeDevices.size(), online, offline, pending);
    }

    /** Live connectivity status counts across the active fleet. See {@link #getFleetStatusCounts}. */
    public record FleetStatusCounts(int totalActive, int online, int offline, int pending) {
    }

    private Map<SensorId, TelemetryEvent> latestEventsFor(Device device) {
        Map<SensorId, TelemetryEvent> result = new HashMap<>();
        for (var sensor : device.sensors()) {
            telemetryRepository.findLatestForSensor(sensor.id()).ifPresent(event -> result.put(sensor.id(), event));
        }
        return result;
    }

    private DeviceHealth calculateHealth(Device device, Map<SensorId, TelemetryEvent> latestPerSensor, Instant now) {
        long activeAnomalies = anomalyRepository.findActiveByDevice(device.id()).size();
        long criticalIncidents = incidentRepository.countActiveCriticalByDevice(device.id());
        return healthCalculator.calculate(device, latestPerSensor, now, activeAnomalies, criticalIncidents);
    }
}
