-- V1: Initial schema for device and sensor management (Phase 2 scope).
-- Phase 1 ships this migration now so that PostgreSQL + Flyway wiring is
-- proven end to end, even though the JPA entities and repositories that
-- read/write these tables are implemented in Phase 2.

CREATE TABLE devices (
    id              UUID PRIMARY KEY,
    name            VARCHAR(200)        NOT NULL,
    description     TEXT,
    device_type     VARCHAR(50)         NOT NULL,
    location        VARCHAR(200),
    status          VARCHAR(20)         NOT NULL,
    created_at      TIMESTAMPTZ         NOT NULL,
    updated_at      TIMESTAMPTZ         NOT NULL,
    last_seen_at    TIMESTAMPTZ,
    CONSTRAINT uq_devices_name UNIQUE (name)
);

CREATE INDEX idx_devices_status ON devices (status);

CREATE TABLE device_tags (
    device_id       UUID        NOT NULL REFERENCES devices (id) ON DELETE CASCADE,
    tag             VARCHAR(100) NOT NULL,
    PRIMARY KEY (device_id, tag)
);

CREATE TABLE sensors (
    id                  UUID PRIMARY KEY,
    device_id           UUID            NOT NULL REFERENCES devices (id) ON DELETE CASCADE,
    name                VARCHAR(200)    NOT NULL,
    metric_type         VARCHAR(50)     NOT NULL,
    unit                VARCHAR(30),
    data_type           VARCHAR(20)     NOT NULL,
    minimum_value       DOUBLE PRECISION,
    maximum_value       DOUBLE PRECISION,
    warning_threshold   DOUBLE PRECISION,
    critical_threshold  DOUBLE PRECISION,
    enabled             BOOLEAN         NOT NULL DEFAULT TRUE
);

CREATE INDEX idx_sensors_device_id ON sensors (device_id);
