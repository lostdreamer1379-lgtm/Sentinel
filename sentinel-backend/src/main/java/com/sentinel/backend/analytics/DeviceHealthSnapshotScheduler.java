package com.sentinel.backend.analytics;

import com.sentinel.core.health.DeviceHealth;
import com.sentinel.core.health.DeviceMonitoringService;
import org.springframework.jdbc.core.BatchPreparedStatementSetter;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;

@Component
class DeviceHealthSnapshotScheduler {
    private final DeviceMonitoringService monitoringService;
    private final JdbcTemplate jdbc;

    DeviceHealthSnapshotScheduler(DeviceMonitoringService monitoringService, JdbcTemplate jdbc) {
        this.monitoringService = monitoringService;
        this.jdbc = jdbc;
    }

    @Scheduled(fixedRate = 300_000, initialDelay = 10_000)
    @Transactional
    public void captureFleetHealth() {
        Instant now = Instant.now();
        List<DeviceHealth> fleet = monitoringService.getFleetHealth(now);
        jdbc.batchUpdate("INSERT INTO device_health_snapshots (device_id, score, recorded_at) VALUES (?, ?, ?)",
                new BatchPreparedStatementSetter() {
                    @Override
                    public void setValues(PreparedStatement statement, int index) throws SQLException {
                        DeviceHealth health = fleet.get(index);
                        statement.setObject(1, health.deviceId().value());
                        statement.setInt(2, health.score());
                        statement.setTimestamp(3, Timestamp.from(now));
                    }

                    @Override
                    public int getBatchSize() {
                        return fleet.size();
                    }
                });
        jdbc.update("DELETE FROM device_health_snapshots WHERE recorded_at < ?",
                Timestamp.from(now.minus(90, ChronoUnit.DAYS)));
    }
}
