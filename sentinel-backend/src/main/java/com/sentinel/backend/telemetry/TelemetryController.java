package com.sentinel.backend.telemetry;

import com.sentinel.core.device.DeviceId;
import com.sentinel.core.sensor.SensorId;
import com.sentinel.core.telemetry.TelemetryQuery;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

import java.time.Duration;
import java.time.Instant;

/**
 * REST controller implementing the telemetry query contract from the
 * product brief's Section 8:
 * <pre>
 * GET /api/v1/telemetry
 * GET /api/v1/devices/{id}/telemetry
 * GET /api/v1/sensors/{id}/telemetry
 * </pre>
 * All three delegate to the same {@link TelemetryQueryService}, differing
 * only in which {@link TelemetryQuery} filter they construct — this
 * mirrors the "shared pipeline" principle on the read side: there is one
 * query path, not three separate implementations that could drift apart.
 */
@RestController
class TelemetryController {

    private final TelemetryQueryService queryService;
    private final TelemetryMaintenanceService maintenanceService;

    TelemetryController(TelemetryQueryService queryService, TelemetryMaintenanceService maintenanceService) {
        this.queryService = queryService;
        this.maintenanceService = maintenanceService;
    }

    @DeleteMapping("/api/v1/telemetry")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void clearAll() {
        maintenanceService.clearAll();
    }

    @GetMapping("/api/v1/telemetry")
    public TelemetryPageResponse queryAll(@RequestParam(name = "page", defaultValue = "0") int page,
                                            @RequestParam(name = "pageSize", defaultValue = "50") int pageSize) {
        return TelemetryPageResponse.from(queryService.query(new TelemetryQuery(null, null, null, null, page, pageSize)));
    }

    @GetMapping("/api/v1/devices/{id}/telemetry")
    public TelemetryPageResponse queryForDevice(@PathVariable("id") String id,
                                                  @RequestParam(name = "page", defaultValue = "0") int page,
                                                  @RequestParam(name = "pageSize", defaultValue = "50") int pageSize) {
        return TelemetryPageResponse.from(queryService.query(TelemetryQuery.forDevice(DeviceId.fromString(id), page, pageSize)));
    }

    @GetMapping("/api/v1/sensors/{id}/telemetry")
    public TelemetryPageResponse queryForSensor(@PathVariable("id") String id,
                                                  @RequestParam(name = "page", defaultValue = "0") int page,
                                                  @RequestParam(name = "pageSize", defaultValue = "50") int pageSize) {
        return TelemetryPageResponse.from(queryService.query(TelemetryQuery.forSensor(SensorId.fromString(id), page, pageSize)));
    }

    /**
     * Aggregated min/max/avg/count for a sensor over the last
     * {@code windowMinutes} (default 60) — the input a sensor-level
     * sparkline or summary stat on the dashboard/device-detail view needs,
     * without the frontend pulling every raw event and computing this
     * itself.
     */
    @GetMapping("/api/v1/sensors/{id}/telemetry/aggregate")
    public TelemetryAggregateResponse aggregateForSensor(@PathVariable("id") String id,
                                                           @RequestParam(name = "windowMinutes", defaultValue = "60") long windowMinutes) {
        Instant now = Instant.now();
        Instant windowStart = now.minus(Duration.ofMinutes(windowMinutes));
        return TelemetryAggregateResponse.from(queryService.aggregate(SensorId.fromString(id), windowStart, now));
    }
}
