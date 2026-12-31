package com.sentinel.backend.anomaly;

import com.sentinel.core.anomaly.AnomalyDetectionService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Instant;

@Component
public class AnomalyDetectionScheduler {

    private static final Logger log = LoggerFactory.getLogger(AnomalyDetectionScheduler.class);

    private final AnomalyDetectionService detectionService;

    public AnomalyDetectionScheduler(AnomalyDetectionService detectionService) {
        this.detectionService = detectionService;
    }

    @Scheduled(fixedDelay = 30_000)
    public void sweep() {
        try {
            int detections = detectionService.sweep(Instant.now());
            if (detections > 0) {
                log.info("Anomaly sweep detected {} stale or disconnected condition(s)", detections);
            }
        } catch (Exception ex) {
            log.error("Anomaly detection sweep failed", ex);
        }
    }
}
