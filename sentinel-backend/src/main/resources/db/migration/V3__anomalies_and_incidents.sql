-- Phase 5: deterministic anomaly records and correlated operator incidents.

CREATE TABLE anomalies (
    id                  UUID PRIMARY KEY,
    correlation_key     VARCHAR(300)    NOT NULL,
    device_id           UUID            NOT NULL,
    sensor_id           UUID,
    rule                VARCHAR(40)     NOT NULL,
    severity            VARCHAR(20)     NOT NULL,
    observed_value      DOUBLE PRECISION,
    expected_range      TEXT,
    first_detected_at   TIMESTAMPTZ     NOT NULL,
    last_detected_at    TIMESTAMPTZ     NOT NULL,
    explanation         TEXT            NOT NULL,
    occurrence_count    BIGINT          NOT NULL,
    active              BOOLEAN         NOT NULL,
    resolved_at         TIMESTAMPTZ
);

CREATE INDEX idx_anomalies_device_last_seen ON anomalies (device_id, last_detected_at DESC);
CREATE INDEX idx_anomalies_correlation_active ON anomalies (correlation_key, active);
CREATE INDEX idx_anomalies_active_severity ON anomalies (active, severity);

CREATE TABLE anomaly_event_refs (
    anomaly_id          UUID        NOT NULL REFERENCES anomalies (id) ON DELETE CASCADE,
    event_order         INTEGER     NOT NULL,
    telemetry_event_id  UUID        NOT NULL,
    PRIMARY KEY (anomaly_id, event_order),
    UNIQUE (anomaly_id, telemetry_event_id)
);

CREATE TABLE incidents (
    id                  UUID PRIMARY KEY,
    correlation_key     VARCHAR(300)    NOT NULL,
    device_id           UUID            NOT NULL,
    sensor_id           UUID,
    detection_source    VARCHAR(40)     NOT NULL,
    created_at          TIMESTAMPTZ     NOT NULL,
    severity            VARCHAR(20)     NOT NULL,
    status              VARCHAR(20)     NOT NULL,
    title               VARCHAR(300)    NOT NULL,
    description         TEXT            NOT NULL,
    assignee            VARCHAR(200),
    updated_at          TIMESTAMPTZ     NOT NULL,
    resolved_at         TIMESTAMPTZ,
    CONSTRAINT uq_incidents_correlation_key UNIQUE (correlation_key)
);

CREATE INDEX idx_incidents_status_created ON incidents (status, created_at DESC);
CREATE INDEX idx_incidents_device_status ON incidents (device_id, status);
CREATE INDEX idx_incidents_severity_status ON incidents (severity, status);

CREATE TABLE incident_anomalies (
    incident_id     UUID        NOT NULL REFERENCES incidents (id) ON DELETE CASCADE,
    anomaly_order   INTEGER     NOT NULL,
    anomaly_id      UUID        NOT NULL REFERENCES anomalies (id),
    PRIMARY KEY (incident_id, anomaly_order),
    UNIQUE (incident_id, anomaly_id)
);

CREATE TABLE incident_event_refs (
    incident_id         UUID        NOT NULL REFERENCES incidents (id) ON DELETE CASCADE,
    event_order         INTEGER     NOT NULL,
    telemetry_event_id  UUID        NOT NULL,
    PRIMARY KEY (incident_id, event_order),
    UNIQUE (incident_id, telemetry_event_id)
);

CREATE TABLE incident_comments (
    incident_id     UUID        NOT NULL REFERENCES incidents (id) ON DELETE CASCADE,
    comment_order   INTEGER     NOT NULL,
    comment_id      VARCHAR(36) NOT NULL,
    author          VARCHAR(200) NOT NULL,
    message         TEXT        NOT NULL,
    created_at      TIMESTAMPTZ NOT NULL,
    PRIMARY KEY (incident_id, comment_order)
);

CREATE TABLE incident_history (
    incident_id     UUID        NOT NULL REFERENCES incidents (id) ON DELETE CASCADE,
    history_order   INTEGER     NOT NULL,
    history_id      VARCHAR(36) NOT NULL,
    action          VARCHAR(40) NOT NULL,
    actor           VARCHAR(200) NOT NULL,
    note            TEXT,
    occurred_at     TIMESTAMPTZ NOT NULL,
    PRIMARY KEY (incident_id, history_order)
);
