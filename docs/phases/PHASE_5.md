# Phase 5 — Anomaly Detection and Incident Management

**Status: Complete**

Phase 5 closes the loop between simulator telemetry and operator action: abnormal conditions produce explainable, persisted anomaly records; correlated detections produce one incident; operators can investigate that incident through its lifecycle and retain a collaboration history.

## Delivered

### Detection and persistence

- Framework-independent `Anomaly` and `Incident` domain models, repository ports, and application services live in `sentinel-core`.
- The deterministic detector evaluates sensor warning/critical thresholds, sudden spikes, sustained threshold readings, sensor range malfunctions, battery depletion, stale telemetry, and missing heartbeats.
- Rule enablement and thresholds are configured in `sentinel.anomaly-detection` in `application.yml`; `GET /api/v1/anomaly-rules` reports the active settings.
- Repeated readings correlate on device, sensor, and rule. Anomaly records retain occurrence count and telemetry event references. Correlated incidents update or reopen rather than creating duplicate incidents.
- The telemetry-processing pipeline notifies the detector for accepted in-order events. A scheduled sweep detects stale telemetry and missed heartbeats.
- Flyway V3 creates anomaly/incident tables plus ordered event references, anomaly associations, incident comments, and incident history.

### Incident workflow and health

- Incident states: `OPEN`, `ACKNOWLEDGED`, `INVESTIGATING`, `RESOLVED`, and `REOPENED`.
- REST operations support list/detail filters, acknowledge, investigate, assign, comment, resolve, and reopen. Operator actions are appended to the ordered timeline.
- Device health is rebalanced to 100 points: Connectivity 30, Recent Telemetry 20, Sensor Status 15, Battery 10, Active Anomalies 15, and Critical Incidents 10. Active anomalies deduct 3 points each; unresolved critical incidents deduct 5 points each, both capped at their factor maximum.
- The Incidents page replaces the placeholder with incident and anomaly views, severity/status/activity filters, incident details, assignment and lifecycle controls, comments, timeline, and read-only detection-rule settings. Filter dropdowns use a custom dark listbox menu rather than native browser option popups.

## Verification

- `mvn -pl sentinel-core test`: **118 tests passed**.
- `mvn -pl sentinel-backend -am -DskipTests compile`: backend and core compiled against the real Spring/JPA dependencies.
- A Phase 5 Spring application instance started against an isolated PostgreSQL database. Flyway applied V1–V3 and Hibernate's `ddl-auto: validate` passed. The anomaly-rules endpoint returned all seven rules.
- HTTP end-to-end check created a device and sensor, ran a threshold-crossing simulation, retrieved persisted anomaly-linked incidents and telemetry references, and exercised acknowledge → investigate → assign → comment → resolve → reopen. The device health endpoint returned the rebalanced score and factors. The temporary server and isolated database were removed afterward.
- Frontend: `npm run build` succeeded; `npm test -- --run` passed **32 tests**.
- The full backend test suite does **not** pass under the available Java 25 runtime: Mockito's pinned Byte Buddy release supports only through Java 23, causing 14 mock initialization errors. The obsolete Phase 1 status expectation was updated for Phase 5. Run the backend suite on Java 21 for full controller-test verification.
