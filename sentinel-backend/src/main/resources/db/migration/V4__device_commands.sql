-- Phase 6: persisted simulated device command lifecycle and adapter-ready parameters.

CREATE TABLE device_commands (
    id              UUID PRIMARY KEY,
    device_id       UUID            NOT NULL,
    command_type    VARCHAR(50)     NOT NULL,
    status          VARCHAR(20)     NOT NULL,
    parameters_json TEXT            NOT NULL,
    created_at      TIMESTAMPTZ     NOT NULL,
    accepted_at     TIMESTAMPTZ,
    completed_at    TIMESTAMPTZ,
    response        TEXT,
    failure_reason  TEXT
);

CREATE INDEX idx_device_commands_device_created
    ON device_commands (device_id, created_at DESC);
CREATE INDEX idx_device_commands_status_created
    ON device_commands (status, created_at DESC);
