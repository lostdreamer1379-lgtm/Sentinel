package com.sentinel.backend.telemetry;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
class TelemetryMaintenanceService {
    private final JdbcTemplate jdbc;

    TelemetryMaintenanceService(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Transactional
    public void clearAll() {
        jdbc.update("DELETE FROM telemetry_events");
    }
}
