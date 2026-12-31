package com.sentinel.backend.anomaly;

import com.sentinel.core.anomaly.AnomalySeverity;
import com.sentinel.core.device.DeviceId;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1")
class AnomalyController {

    private final AnomalyQueryService service;

    AnomalyController(AnomalyQueryService service) {
        this.service = service;
    }

    @GetMapping("/anomalies")
    public List<AnomalyResponse> listAnomalies(
            @RequestParam(name = "deviceId", required = false) String deviceId,
            @RequestParam(name = "severity", required = false) AnomalySeverity severity,
            @RequestParam(name = "active", required = false) Boolean active) {
        DeviceId parsedDeviceId = deviceId == null ? null : DeviceId.fromString(deviceId);
        return service.list(parsedDeviceId, severity, active).stream().map(AnomalyResponse::from).toList();
    }

    @GetMapping("/anomaly-rules")
    public List<AnomalyRuleResponse> listRules() {
        return service.rules();
    }
}
