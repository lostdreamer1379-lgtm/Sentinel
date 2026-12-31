package com.sentinel.backend.telemetry;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
class ProcessingMetricsController {
    private final TelemetryIngestionEngine engine;

    ProcessingMetricsController(TelemetryIngestionEngine engine) {
        this.engine = engine;
    }

    @GetMapping("/api/v1/operations/processing-metrics")
    public TelemetryIngestionEngine.ProcessingMetrics metrics() {
        return engine.snapshot();
    }
}
