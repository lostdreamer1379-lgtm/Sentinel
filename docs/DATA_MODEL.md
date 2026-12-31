# Sentinel — Data Model

## 1. Implemented in Phase 1

Only `Device` and `Sensor` are implemented as domain entities so far (in `sentinel-core`), and only their PostgreSQL schema exists (`V1__init_devices_and_sensors.sql`). No JPA entity classes or repository implementations exist yet in `sentinel-backend` — those are Phase 2 scope. This document describes both what exists now and the full planned model, clearly separated.

### 1.1 Entity relationship diagram (implemented tables)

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

## 1.7 Device health calculation (Phase 4)

`DeviceHealth` is **computed on demand, never persisted** — there is no `device_health` table. A score is always fresh as of the request that asked for it.

Scoring is a documented, fixed-weight formula (never machine-learned, never opaque) totalling 100 points across four factors:

| Factor | Max points | Basis |
|---|---|---|
| Connectivity | 40 | `DeviceStatus`: full credit if `ONLINE`, half if `PENDING`, zero if `OFFLINE`/`DISABLED`/`ARCHIVED` |
| Recent Telemetry | 25 | Full credit within 5 minutes of the most recent event; linear decay to zero by 30 minutes; zero with no telemetry at all |
| Sensor Status | 20 | Fraction of the device's sensors that are enabled; full credit if no sensors configured |
| Battery | 15 | Lowest recent reading among any `BATTERY_PERCENTAGE` sensors, scaled linearly; full credit if no battery sensor exists |

**Honest gap:** the product brief's Section 5.4 also calls for active-anomaly and critical-incident inputs. Neither `Anomaly` nor `Incident` exists yet (Phase 5). Rather than reserve unused headroom or invent a placeholder penalty, the four factors above intentionally sum to the full 100 points on their own. When Phase 5 ships those entities, this formula will be **rebalanced** (every factor's weight revisited, not just a fifth factor appended) — see `DeviceHealthCalculator`'s Javadoc in `sentinel-core`, which is the authoritative, always-current specification of this calculation.

## 1.8 Connectivity monitoring (Phase 4)

`ConnectivityMonitor.sweep()` marks an `ONLINE` device `OFFLINE` once it misses its heartbeat window (default 2 minutes — deliberately longer than the health calculator's 30-minute telemetry-staleness window, since changing `DeviceStatus` is a stronger claim than scoring lower on one factor). In `sentinel-backend`, `ConnectivityMonitorScheduler` drives this sweep every 30 seconds via Spring's `@Scheduled` — a different scheduling mechanism from `SimulationRunner`'s hand-rolled `ScheduledExecutorService`, deliberately: see that scheduler's Javadoc for why each is the right tool for its respective job.

## 2. Planned full model (not yet implemented)

The complete domain model from the product brief, for forward reference. These entities do not exist in code yet; they are documented here so the Phase 1 schema design doesn't paint the implemented tables into a corner.

| Entity | Introduced in | Purpose |
|---|---|---|
| `Simulation` | Phase 3 | Tracks a running/paused/stopped virtual device simulation: scenario, interval, generated/processed/failed counts, random seed. |
| `TelemetryEvent` | Phase 3 | A single sensor reading passing through the shared processing pipeline (simulated or, eventually, real). |
| `Anomaly` | Phase 5 | A detected rule violation: device, sensor, rule, severity, observed value, expected range, explanation. |
| `Incident` | Phase 5 | Correlates one or more anomalies into one operator-facing incident with a lifecycle (OPEN → ACKNOWLEDGED → INVESTIGATING → RESOLVED, with REOPENED). |
| `DeviceCommand` | Phase 6 | A simulated command sent to a device (restart, change interval, enable/disable sensor, diagnostics) with accepted/executed/failed/timed-out status. |
| `IncidentComment`, `IncidentHistory`, `AuditEvent` | Phase 5–7 | Supporting records for incident collaboration and audit trails. |

Full relationships between these and `Device`/`Sensor` will be added to this document as each phase implements them — this document is updated alongside the code, not written speculatively ahead of it.
