package com.sentinel.backend.health;

import com.sentinel.core.device.DeviceId;
import com.sentinel.core.health.DeviceHealth;
import com.sentinel.core.health.DeviceMonitoringService;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.List;

/**
 * REST controller implementing {@code GET /api/v1/devices/{id}/health}
 * (product brief Section 8) plus a fleet-wide summary endpoint for the
 * dashboard. {@code @Transactional(readOnly = true)} is applied directly
 * here rather than via a separate transactional wrapper class, unlike
 * device/simulation management: there is no write-side orchestration for
 * health (it is purely a read/query concern, computed fresh on every
 * request from current device/telemetry state, never itself persisted),
 * so there is no framework-free orchestration service worth wrapping
 * beyond {@code DeviceMonitoringService} itself — the same reasoning as
 * {@code TelemetryQueryService} in the telemetry package.
 */
@RestController
class HealthController {

    private final DeviceMonitoringService monitoringService;

    HealthController(DeviceMonitoringService monitoringService) {
        this.monitoringService = monitoringService;
    }

    @GetMapping("/api/v1/devices/{id}/health")
    @Transactional(readOnly = true)
    public DeviceHealthResponse getDeviceHealth(@PathVariable("id") String id) {
        DeviceHealth health = monitoringService.getDeviceHealth(DeviceId.fromString(id), Instant.now());
        return DeviceHealthResponse.from(health);
    }

    @GetMapping("/api/v1/fleet/summary")
    @Transactional(readOnly = true)
    public FleetSummaryResponse getFleetSummary() {
        List<DeviceHealth> fleetHealth = monitoringService.getFleetHealth(Instant.now());
        DeviceMonitoringService.FleetStatusCounts statusCounts = monitoringService.getFleetStatusCounts();

        double averageScore = fleetHealth.isEmpty()
                ? 0.0
                : fleetHealth.stream().mapToInt(DeviceHealth::score).average().orElse(0.0);

        return new FleetSummaryResponse(
                statusCounts.totalActive(),
                statusCounts.online(),
                statusCounts.offline(),
                statusCounts.pending(),
                Math.round(averageScore * 10) / 10.0);
    }
}
