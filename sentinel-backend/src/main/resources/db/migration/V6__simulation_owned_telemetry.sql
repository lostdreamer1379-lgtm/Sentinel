-- Associate simulator readings with their run so stopping/deleting a run also
-- removes exactly the telemetry it generated. Older readings remain unowned.
ALTER TABLE telemetry_events
    ADD COLUMN simulation_id UUID;

ALTER TABLE telemetry_events
    ADD CONSTRAINT fk_telemetry_events_simulation
        FOREIGN KEY (simulation_id) REFERENCES simulations (id) ON DELETE CASCADE;

CREATE INDEX idx_telemetry_simulation_id ON telemetry_events (simulation_id);

-- Event-reference rows must not outlive the telemetry they refer to.
ALTER TABLE anomaly_event_refs
    ADD CONSTRAINT fk_anomaly_event_refs_telemetry
        FOREIGN KEY (telemetry_event_id) REFERENCES telemetry_events (id) ON DELETE CASCADE;

ALTER TABLE incident_event_refs
    ADD CONSTRAINT fk_incident_event_refs_telemetry
        FOREIGN KEY (telemetry_event_id) REFERENCES telemetry_events (id) ON DELETE CASCADE;
