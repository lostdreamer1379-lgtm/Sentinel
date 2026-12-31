package com.sentinel.backend.anomaly;

import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/anomaly-scheduling")
class AnomalySchedulingController {
    private final AnomalyIncidentScheduler scheduler;

    AnomalySchedulingController(AnomalyIncidentScheduler scheduler) {
        this.scheduler = scheduler;
    }

    @GetMapping
    public AnomalySchedulingSnapshot getSnapshot() {
        return scheduler.snapshot();
    }

    @PutMapping
    public AnomalySchedulingSnapshot updateSelection(@Valid @RequestBody AnomalySchedulingUpdateRequest request) {
        scheduler.updateSelection(request.mode(), request.algorithm());
        return scheduler.snapshot();
    }
}
