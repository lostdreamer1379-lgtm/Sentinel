package com.sentinel.backend.analytics;

import com.sentinel.backend.telemetry.TelemetryIngestionEngine;
import com.sentinel.core.health.DeviceHealth;
import com.sentinel.core.health.DeviceMonitoringService;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
class AnalyticsService {
    private final JdbcTemplate jdbc;
    private final DeviceMonitoringService monitoringService;
    private final TelemetryIngestionEngine ingestionEngine;

    AnalyticsService(JdbcTemplate jdbc, DeviceMonitoringService monitoringService,
                     TelemetryIngestionEngine ingestionEngine) {
        this.jdbc = jdbc;
        this.monitoringService = monitoringService;
        this.ingestionEngine = ingestionEngine;
    }

    @Transactional(readOnly = true)
    AnalyticsResponse summarize(String requestedWindow, int requestedAnomalyPage) {
        AnalyticsWindow window = AnalyticsWindow.parse(requestedWindow);
        long anomalyOffset = Math.max(0, requestedAnomalyPage) * 10L;
        Instant to = Instant.now();
        Instant from = to.minus(window.duration());

        List<DeviceUptimeRow> uptimeRows = jdbc.query(
                "WITH candidates AS (" +
                        " SELECT device_id, status, changed_at FROM device_status_history WHERE changed_at < ? " +
                        " AND (device_id, changed_at) IN (SELECT device_id, MAX(changed_at) FROM device_status_history " +
                        " WHERE changed_at < ? GROUP BY device_id)" +
                        " UNION ALL SELECT device_id, status, changed_at FROM device_status_history " +
                        " WHERE changed_at >= ? AND changed_at < ?" +
                        "), timeline AS (" +
                        " SELECT device_id, status, GREATEST(changed_at, ?) AS start_at FROM candidates" +
                        "), spans AS (" +
                        " SELECT device_id, status, start_at, LEAD(start_at, 1, ?) OVER " +
                        " (PARTITION BY device_id ORDER BY start_at) AS end_at FROM timeline" +
                        ") SELECT d.id, d.name, COALESCE(SUM(EXTRACT(EPOCH FROM (s.end_at - s.start_at))) " +
                        " FILTER (WHERE s.status = 'ONLINE'), 0) AS online_seconds, " +
                        " GREATEST(0, EXTRACT(EPOCH FROM (? - GREATEST(?, d.created_at)))) AS active_seconds " +
                        " FROM devices d LEFT JOIN spans s ON s.device_id = d.id " +
                        " WHERE d.status NOT IN ('DISABLED', 'ARCHIVED') GROUP BY d.id, d.name, d.created_at " +
                        " ORDER BY d.name",
                (rs, rowNum) -> new DeviceUptimeRow(
                        rs.getObject("id", UUID.class).toString(),
                        rs.getString("name"),
                        rs.getDouble("online_seconds"),
                        rs.getDouble("active_seconds")),
                Timestamp.from(from), Timestamp.from(from), Timestamp.from(from), Timestamp.from(to),
                Timestamp.from(from), Timestamp.from(to), Timestamp.from(to), Timestamp.from(from));

        List<DeviceHealth> fleetHealth = monitoringService.getFleetHealth(to);
        long onlineCount = jdbc.queryForObject("SELECT COUNT(*) FROM devices WHERE status = 'ONLINE'", Long.class);
        long offlineCount = jdbc.queryForObject("SELECT COUNT(*) FROM devices WHERE status = 'OFFLINE'", Long.class);
        long pendingCount = jdbc.queryForObject("SELECT COUNT(*) FROM devices WHERE status = 'PENDING'", Long.class);
        double averageHealth = fleetHealth.isEmpty() ? 0
                : fleetHealth.stream().mapToInt(DeviceHealth::score).average().orElse(0);

        String bucket = window.bucket();
        List<AnalyticsResponse.CountPoint> telemetryVolume = jdbc.query(
                "SELECT date_trunc(?, received_at) AS bucket_at, COUNT(*) AS total " +
                        "FROM telemetry_events WHERE received_at >= ? AND received_at < ? " +
                        "GROUP BY bucket_at ORDER BY bucket_at",
                (rs, rowNum) -> new AnalyticsResponse.CountPoint(
                        rs.getTimestamp("bucket_at").toInstant(), rs.getLong("total")),
                bucket, Timestamp.from(from), Timestamp.from(to));
        long telemetryTotal = jdbc.queryForObject(
                "SELECT COUNT(*) FROM telemetry_events WHERE received_at >= ? AND received_at < ?",
                Long.class, Timestamp.from(from), Timestamp.from(to));

        List<AnalyticsResponse.CountPoint> incidentFrequency = jdbc.query(
                "SELECT date_trunc(?, created_at) AS bucket_at, COUNT(*) AS total " +
                        "FROM incidents WHERE created_at >= ? AND created_at < ? " +
                        "GROUP BY bucket_at ORDER BY bucket_at",
                (rs, rowNum) -> new AnalyticsResponse.CountPoint(
                        rs.getTimestamp("bucket_at").toInstant(), rs.getLong("total")),
                bucket, Timestamp.from(from), Timestamp.from(to));
        long incidentTotal = jdbc.queryForObject(
                "SELECT COUNT(*) FROM incidents WHERE created_at >= ? AND created_at < ?",
                Long.class, Timestamp.from(from), Timestamp.from(to));
        long critical = jdbc.queryForObject(
                "SELECT COUNT(*) FROM incidents WHERE created_at >= ? AND created_at < ? AND severity = 'CRITICAL'",
                Long.class, Timestamp.from(from), Timestamp.from(to));
        long warning = jdbc.queryForObject(
                "SELECT COUNT(*) FROM incidents WHERE created_at >= ? AND created_at < ? AND severity = 'WARNING'",
                Long.class, Timestamp.from(from), Timestamp.from(to));
        List<AnalyticsResponse.CountPoint> reopenedIncidentFrequency = jdbc.query(
                "SELECT date_trunc(?, occurred_at) AS bucket_at, COUNT(*) AS total " +
                        "FROM incident_history WHERE action = 'REOPENED' AND occurred_at >= ? AND occurred_at < ? " +
                        "GROUP BY bucket_at ORDER BY bucket_at",
                (rs, rowNum) -> new AnalyticsResponse.CountPoint(
                        rs.getTimestamp("bucket_at").toInstant(), rs.getLong("total")),
                bucket, Timestamp.from(from), Timestamp.from(to));
        long reopenedIncidentTotal = jdbc.queryForObject(
                "SELECT COUNT(*) FROM incident_history WHERE action = 'REOPENED' AND occurred_at >= ? AND occurred_at < ?",
                Long.class, Timestamp.from(from), Timestamp.from(to));

        List<AnalyticsResponse.SensorPoint> sensorTrends = jdbc.query(
                "SELECT s.id AS sensor_id, s.name AS sensor_name, s.unit, " +
                        "date_trunc(?, t.event_timestamp) AS bucket_at, AVG(t.value) AS average_value, " +
                        "MIN(t.value) AS minimum_value, MAX(t.value) AS maximum_value, COUNT(*) AS total " +
                        "FROM telemetry_events t JOIN sensors s ON s.id = t.sensor_id " +
                        "WHERE t.event_timestamp >= ? AND t.event_timestamp < ? " +
                        "GROUP BY s.id, s.name, s.unit, bucket_at ORDER BY bucket_at, s.name",
                (rs, rowNum) -> new AnalyticsResponse.SensorPoint(
                        rs.getObject("sensor_id", UUID.class).toString(),
                        rs.getString("sensor_name"), rs.getString("unit"),
                        rs.getTimestamp("bucket_at").toInstant(), rs.getDouble("average_value"),
                        rs.getDouble("minimum_value"), rs.getDouble("maximum_value"), rs.getLong("total")),
                bucket, Timestamp.from(from), Timestamp.from(to));

        List<AnalyticsResponse.HealthPoint> healthTrend = jdbc.query(
                "SELECT date_trunc(?, recorded_at) AS bucket_at, AVG(score) AS average_score " +
                        "FROM device_health_snapshots WHERE recorded_at >= ? AND recorded_at < ? " +
                        "GROUP BY bucket_at ORDER BY bucket_at",
                (rs, rowNum) -> new AnalyticsResponse.HealthPoint(
                        rs.getTimestamp("bucket_at").toInstant(), rs.getDouble("average_score")),
                bucket, Timestamp.from(from), Timestamp.from(to));

        List<AnalyticsResponse.ProblemDevice> problematic = jdbc.query(
                "SELECT d.id, d.name, " +
                        "(SELECT COUNT(*) FROM anomalies a WHERE a.device_id = d.id AND a.active = TRUE " +
                        "AND EXISTS (SELECT 1 FROM anomaly_event_refs r WHERE r.anomaly_id = a.id)) AS anomaly_count, " +
                        "(SELECT COUNT(*) FROM incidents i WHERE i.device_id = d.id AND i.status <> 'RESOLVED') AS incident_count " +
                        "FROM devices d WHERE d.status NOT IN ('DISABLED', 'ARCHIVED') " +
                        "AND (EXISTS (SELECT 1 FROM anomalies a WHERE a.device_id = d.id AND a.active = TRUE " +
                        "AND EXISTS (SELECT 1 FROM anomaly_event_refs r WHERE r.anomaly_id = a.id)) " +
                        "OR EXISTS (SELECT 1 FROM incidents i WHERE i.device_id = d.id AND i.status <> 'RESOLVED')) " +
                        "ORDER BY incident_count DESC, anomaly_count DESC, d.name LIMIT 10",
                (rs, rowNum) -> new AnalyticsResponse.ProblemDevice(
                        rs.getObject("id", UUID.class).toString(), rs.getString("name"),
                        rs.getLong("anomaly_count"), rs.getLong("incident_count")));

        List<AnalyticsResponse.HistoricalAnomaly> recentAnomalies = jdbc.query(
                "SELECT a.id, d.name AS device_name, a.rule, a.severity, a.first_detected_at, " +
                        "a.explanation, a.active FROM anomalies a JOIN devices d ON d.id = a.device_id " +
                        "WHERE a.first_detected_at >= ? AND a.first_detected_at < ? " +
                        "AND EXISTS (SELECT 1 FROM anomaly_event_refs r WHERE r.anomaly_id = a.id) " +
                        "ORDER BY a.first_detected_at DESC LIMIT 10 OFFSET ?",
                (rs, rowNum) -> new AnalyticsResponse.HistoricalAnomaly(
                        rs.getObject("id", UUID.class).toString(), rs.getString("device_name"),
                        rs.getString("rule"), rs.getString("severity"),
                        rs.getTimestamp("first_detected_at").toInstant(),
                        rs.getString("explanation"), rs.getBoolean("active")),
                Timestamp.from(from), Timestamp.from(to), anomalyOffset);
        long historicalAnomalies = jdbc.queryForObject(
                "SELECT COUNT(*) FROM anomalies a WHERE a.first_detected_at >= ? AND a.first_detected_at < ? " +
                        "AND EXISTS (SELECT 1 FROM anomaly_event_refs r WHERE r.anomaly_id = a.id)",
                Long.class, Timestamp.from(from), Timestamp.from(to));
        TelemetryIngestionEngine.ProcessingMetrics metrics = ingestionEngine.snapshot();
        List<AnalyticsResponse.DeviceUptime> uptime = uptimeRows.stream()
                .map(row -> new AnalyticsResponse.DeviceUptime(row.id(), row.name(),
                        row.activeSeconds() <= 0 ? 0 : round(row.onlineSeconds() * 100 / row.activeSeconds())))
                .toList();

        return new AnalyticsResponse(window.value(), from, to,
                new AnalyticsResponse.Fleet(uptimeRows.size(), onlineCount, offlineCount, pendingCount,
                        round(averageHealth), uptime),
                new AnalyticsResponse.Telemetry(telemetryTotal, telemetryVolume),
                new AnalyticsResponse.Incidents(incidentTotal, critical, warning, reopenedIncidentTotal,
                        incidentFrequency, reopenedIncidentFrequency),
                sensorTrends, healthTrend, problematic, recentAnomalies, historicalAnomalies,
                new AnalyticsResponse.Processing(metrics.submitted(), metrics.processed(), metrics.duplicate(),
                        metrics.rejected(), metrics.backpressureRejected(), metrics.queueDepth(),
                        metrics.queueCapacity(), metrics.workerCount(), metrics.averageLatencyMillis(),
                        metrics.p95LatencyMillis(), metrics.p99LatencyMillis()));
    }

    private double round(double value) {
        return Math.round(value * 10.0) / 10.0;
    }

    private record DeviceUptimeRow(String id, String name, double onlineSeconds, double activeSeconds) {
    }
}
