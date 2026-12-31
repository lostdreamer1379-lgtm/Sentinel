package com.sentinel.backend.anomaly;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
class AnomalyHistoryMaintenanceService {
    private final JdbcTemplate jdbc;
    private final AnomalyIncidentScheduler scheduler;

    AnomalyHistoryMaintenanceService(JdbcTemplate jdbc, AnomalyIncidentScheduler scheduler) {
        this.jdbc = jdbc;
        this.scheduler = scheduler;
    }

    @Transactional
    public void clearAll() {
        scheduler.clearAnomalyHistory(() -> {
            // Incidents remain; only their links to the cleared anomaly records are removed.
            jdbc.update("DELETE FROM incident_anomalies");
            jdbc.update("DELETE FROM anomalies");
        });
    }
}
