-- V2: Simulation lifecycle tracking and telemetry event storage (Phase 3 scope).

CREATE TABLE simulations (
    id                  UUID PRIMARY KEY,
    device_id           UUID            NOT NULL REFERENCES devices (id) ON DELETE CASCADE,
    scenario_type       VARCHAR(50)     NOT NULL,
    status              VARCHAR(20)     NOT NULL,
    interval_millis     BIGINT          NOT NULL,
    created_at          TIMESTAMPTZ     NOT NULL,
    started_at          TIMESTAMPTZ,
    stopped_at          TIMESTAMPTZ,
    generated_count     BIGINT          NOT NULL DEFAULT 0,
    processed_count     BIGINT          NOT NULL DEFAULT 0,
    failed_count        BIGINT          NOT NULL DEFAULT 0,
    random_seed         BIGINT
);

CREATE INDEX idx_simulations_device_id ON simulations (device_id);
CREATE INDEX idx_simulations_status ON simulations (status);

CREATE TABLE telemetry_events (
    id                  UUID PRIMARY KEY,
    device_id           UUID                NOT NULL,
    sensor_id           UUID                NOT NULL,
    value               DOUBLE PRECISION    NOT NULL,
    unit                VARCHAR(30),
    event_timestamp     TIMESTAMPTZ         NOT NULL,
    received_at         TIMESTAMPTZ         NOT NULL,
    sequence_number     BIGINT,
    source              VARCHAR(20)         NOT NULL
);

-- Matches the indexes declared on TelemetryEventEntity (@Index annotations) - this migration is
-- the source of truth for the actual schema; Hibernate's ddl-auto is "validate" (never
-- auto-generates), so these must be kept in sync by hand whenever the entity's @Index list changes.
CREATE INDEX idx_telemetry_sensor_timestamp ON telemetry_events (sensor_id, event_timestamp);
CREATE INDEX idx_telemetry_device_timestamp ON telemetry_events (device_id, event_timestamp);

-- No foreign keys from telemetry_events to devices/sensors: telemetry must remain queryable and
-- intact even if a device or sensor is later archived or removed, which is why device_id/sensor_id
-- here are plain UUID columns rather than FK references (unlike simulations.device_id above, where
-- cascading delete on device removal is the desired behavior for simulation history).
