package com.sentinel.backend.anomaly;

import com.sentinel.core.anomaly.AnomalySeverity;
import com.sentinel.core.anomaly.AnomalyRule;
import com.sentinel.core.device.DeviceId;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1")
class AnomalyController {

    private final AnomalyQueryService service;
    private final AnomalyHistoryMaintenanceService historyMaintenanceService;

    AnomalyController(AnomalyQueryService service, AnomalyHistoryMaintenanceService historyMaintenanceService) {
        this.service = service;
        this.historyMaintenanceService = historyMaintenanceService;
    }

    @DeleteMapping("/anomalies/history")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void clearAnomalyHistory() {
        historyMaintenanceService.clearAll();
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

    @PutMapping("/anomaly-rules/{rule}")
    public AnomalyRuleResponse updateRule(@PathVariable("rule") AnomalyRule rule,
                                          @Valid @RequestBody AnomalyRuleUpdateRequest request) {
        return service.updateRule(rule, request.enabled());
    }
}
