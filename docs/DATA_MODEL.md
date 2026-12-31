# Sentinel — Data Model

## 1. Implemented model

The current PostgreSQL schema is managed by Flyway migrations V1–V6. Domain entities and services live in `sentinel-core`; Spring/JPA persistence adapters live in `sentinel-backend`.

### 1.1 Device and sensor tables

V1 creates the device, tag, and sensor tables. V2 adds simulations and telemetry events. V3 adds anomalies, incidents, their ordered references, comments, and history. V4 adds persisted simulated device commands. V6 associates simulator telemetry with its simulation and cascades deletion through telemetry event references.

```mermaid
erDiagram
    DEVICE ||--o{ SENSOR : "has"
    DEVICE ||--o{ DEVICE_TAG : "tagged with"

    DEVICE {
        uuid id PK
        varchar name UK
        text description
        varchar device_type
        varchar location
        varchar status
        timestamptz created_at
        timestamptz updated_at
        timestamptz last_seen_at
    }

    DEVICE_TAG {
        uuid device_id FK
        varchar tag
    }

    SENSOR {
        uuid id PK
        uuid device_id FK
        varchar name
        varchar metric_type
        varchar unit
        varchar data_type
        double minimum_value
        double maximum_value
        double warning_threshold
        double critical_threshold
        boolean enabled
    }
```

### 1.2 Aggregate boundary

`Device` is the aggregate root. `Sensor` is only ever created, modified, or removed through its owning `Device` (`Device.addSensor`, `Device.removeSensor`) — there is deliberately no standalone `SensorRepository`. This means an invariant like "no two enabled sensors on the same device share a name" is enforced in exactly one place (`Device.addSensor`) rather than wherever a sensor happens to be persisted.

### 1.3 Value objects

- `DeviceId`, `SensorId` — type-safe UUID wrappers (Java `record`s) so the compiler catches a sensor ID passed where a device ID was expected, instead of that becoming a runtime bug.
- `Sensor.ThresholdViolation` — the result of evaluating a reading against a sensor's configured thresholds (`WARNING` / `CRITICAL` level, observed value, threshold crossed).

### 1.4 Enums

- `DeviceStatus` — `PENDING`, `ONLINE`, `OFFLINE`, `DISABLED`, `ARCHIVED`. Distinct from device *health* (a calculated score, Phase 4) — status is connectivity-derived except for the two explicit operator actions, `DISABLED` and `ARCHIVED`.
- `DeviceType` — `GATEWAY`, `SENSOR_NODE`, `CAMERA`, `CONTROLLER`, `WEARABLE`, `VEHICLE_TRACKER`, `ENVIRONMENTAL_STATION`, `OTHER`.
- `MetricType` — `TEMPERATURE`, `HUMIDITY`, `PRESSURE`, `VOLTAGE`, `CURRENT`, `POWER`, `BATTERY_PERCENTAGE`, `VIBRATION`, `CO2`, `CUSTOM`. `CUSTOM` is the deliberate extension point that lets a user register a sensor type the code was never explicitly written to know about — paired with the sensor's free-text `name`/`unit` fields — satisfying the "no source code changes needed to register a new device" requirement.
- `SensorDataType` — `NUMERIC`, `INTEGER`, `BOOLEAN`.

### 1.5 Domain invariants enforced today

- A device name must not be blank.
- A sensor's `minimumValue` must not exceed its `maximumValue`.
- A sensor's `warningThreshold` and `criticalThreshold` must not be numerically equal (makes the warning state unreachable).
- A device cannot have two *enabled* sensors sharing the same name (case-insensitive).
- `DeviceStatus` transitions are validated: an `ARCHIVED` device cannot be re-enabled or disabled (terminal state); double-archiving is rejected.

### 1.6 State transitions implemented

```mermaid
stateDiagram-v2
    [*] --> PENDING: register()
    PENDING --> ONLINE: recordHeartbeat()
    ONLINE --> OFFLINE: markOffline()
    OFFLINE --> ONLINE: recordHeartbeat()
    PENDING --> DISABLED: disable()
    ONLINE --> DISABLED: disable()
    OFFLINE --> DISABLED: disable()
    DISABLED --> ARCHIVED: archive()
    PENDING --> ARCHIVED: archive()
    ONLINE --> ARCHIVED: archive()
    OFFLINE --> ARCHIVED: archive()
    ARCHIVED --> [*]
```

## 1.7 Device health calculation (introduced Phase 4, rebalanced Phase 5)

`DeviceHealth` is **computed on demand, never persisted** — there is no `device_health` table. A score is always fresh as of the request that asked for it.

Scoring is a documented, fixed-weight formula (never machine-learned, never opaque) totalling 100 points across six factors:

| Factor | Max points | Basis |
|---|---|---|
| Connectivity | 30 | Full credit if `ONLINE`, half if `PENDING`, zero otherwise |
| Recent Telemetry | 20 | Full credit within 5 minutes of the most recent event; linear decay to zero by 30 minutes; zero with no telemetry |
| Sensor Status | 15 | Fraction of the device's sensors that are enabled; full credit if no sensors are configured |
| Battery | 10 | Lowest recent `BATTERY_PERCENTAGE` reading, scaled linearly; full credit when no battery sensor is configured |
| Active Anomalies | 15 | Deduct 3 points per active anomaly, capped at 15 points |
| Critical Incidents | 10 | Deduct 5 points per unresolved critical incident, capped at 10 points |

The calculation is performed on demand. Counts come from persisted active anomalies and unresolved critical incidents; disabled and archived devices are not included in the active fleet health score.

## 1.8 Connectivity monitoring (Phase 4)

`ConnectivityMonitor.sweep()` marks an `ONLINE` device `OFFLINE` once it misses its heartbeat window (default 2 minutes, shorter than the health calculator's 30-minute telemetry-staleness window). In `sentinel-backend`, `ConnectivityMonitorScheduler` drives this sweep every 30 seconds via Spring's `@Scheduled` — a different scheduling mechanism from `SimulationRunner`'s hand-rolled `ScheduledExecutorService`, deliberately: see that scheduler's Javadoc for why each is the right tool for its respective job.

## 2. Phase 5 anomaly and incident model

`Anomaly` is a persisted detection record keyed for correlation by device, sensor and rule. Repeated detections update occurrence count, last-detected time, explanation, and telemetry event references. Detection settings are bound from `sentinel.anomaly-detection` in `application.yml`; the read-only rules endpoint exposes the settings currently in use.

`Incident` is an operator-facing aggregate correlated to the detected condition. It preserves lifecycle transitions, assignment, comments, and ordered history entries in element-collection tables. A repeated condition updates/reopens the existing incident rather than creating duplicate incident records. Flyway V3 creates `anomalies`, `incidents`, their ordered event/anomaly references, comments, and history.

## 3. Phase 6 device command model

V4 creates `device_commands`, containing a device ID, command type, lifecycle status, JSON parameters, timestamps, response, and failure reason. `DeviceCommand` is a framework-independent aggregate in `sentinel-core`; `JpaDeviceCommandRepositoryAdapter` serializes parameters and persists status transitions through Spring Data JPA.

Command types: `REQUEST_STATUS`, `CHANGE_REPORTING_INTERVAL`, `RESTART_DEVICE`, `ENABLE_SENSOR`, `DISABLE_SENSOR`, `REQUEST_DIAGNOSTICS`, and `CHANGE_SIMULATION_SCENARIO`. Command statuses: `ACCEPTED`, `EXECUTED`, `FAILED`, `TIMED_OUT`.

## 4. Phase 7 identity, audit, and analytics records

V5 adds `app_users` for username, BCrypt password hash, role, enabled state, and creation time; `audit_events` for actor, HTTP method, resource, outcome, and occurrence time; `device_status_history` for lifecycle/uptime transitions; and `device_health_snapshots` for historical health analytics. These records intentionally do not store API request bodies. Device status history is seeded from existing device creation/status values during migration; subsequent status changes are captured by the JPA adapter.

The snapshot table is time-indexed by device and timestamp. The scheduler records health approximately every five minutes and prunes snapshots older than 90 days. Analytics also queries existing telemetry, anomaly, and incident tables; it does not duplicate those domain records.

Flyway V1–V5 and Hibernate schema validation have been executed successfully against the local PostgreSQL service. The analytics queries still need a signed-in request with representative data before release. See `docs/LOCAL_HANDOFF.md`.
