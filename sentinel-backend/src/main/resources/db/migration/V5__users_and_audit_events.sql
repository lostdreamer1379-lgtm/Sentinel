CREATE TABLE app_users (
    id              UUID PRIMARY KEY,
    username        VARCHAR(100) NOT NULL,
    password_hash   VARCHAR(100) NOT NULL,
    role            VARCHAR(20) NOT NULL,
    enabled         BOOLEAN NOT NULL DEFAULT TRUE,
    created_at      TIMESTAMPTZ NOT NULL,
    CONSTRAINT uq_app_users_username UNIQUE (username)
);

CREATE TABLE audit_events (
    id              UUID PRIMARY KEY,
    actor           VARCHAR(100),
    action          VARCHAR(20) NOT NULL,
    resource        VARCHAR(500) NOT NULL,
    outcome         VARCHAR(20) NOT NULL,
    occurred_at     TIMESTAMPTZ NOT NULL
);

CREATE INDEX idx_audit_events_occurred_at ON audit_events (occurred_at DESC);
CREATE INDEX idx_audit_events_actor_occurred_at ON audit_events (actor, occurred_at DESC);

CREATE TABLE device_status_history (
    id              BIGSERIAL PRIMARY KEY,
    device_id       UUID NOT NULL,
    status          VARCHAR(20) NOT NULL,
    changed_at      TIMESTAMPTZ NOT NULL
);

CREATE INDEX idx_device_status_history_device_time
    ON device_status_history (device_id, changed_at);

INSERT INTO device_status_history (device_id, status, changed_at)
SELECT id, status, created_at FROM devices;

CREATE TABLE device_health_snapshots (
    id              BIGSERIAL PRIMARY KEY,
    device_id       UUID NOT NULL,
    score           INTEGER NOT NULL CHECK (score BETWEEN 0 AND 100),
    recorded_at     TIMESTAMPTZ NOT NULL
);

CREATE INDEX idx_device_health_snapshots_device_time
    ON device_health_snapshots (device_id, recorded_at DESC);
