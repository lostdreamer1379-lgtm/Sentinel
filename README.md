# Sentinel

**Intelligent IoT Device Operations and Monitoring Platform.**

Sentinel lets operators register virtual IoT devices, configure sensors, simulate realistic telemetry, detect anomalies, and manage the resulting incidents through one operational dashboard. Java is the engineering core of the product: the domain model, concurrency engine, simulator and telemetry pipeline are all genuine Java engineering, not a thin layer between a frontend and a database.

> **Current status: Phases 1–8 implemented; release verification is incomplete.** Sentinel includes persisted analytics, JWT authentication, role-based authorization, audit history, account management, and the Phase 6 bounded telemetry/simulation workflows. PostgreSQL-backed and browser/API verification remain release gates; see [LOCAL_HANDOFF.md](docs/LOCAL_HANDOFF.md).

## 1. Product introduction

Sentinel solves the operational problems that come with running a fleet of IoT devices: monitoring large numbers of devices, detecting disconnections and abnormal readings, avoiding alert storms, managing incidents end to end, and giving operators a single place to see fleet health. The full product vision, problem statement and philosophy are in [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md).

## 2. Current features

**Phase 1 — Foundation:**
- Maven multi-module backend skeleton (`sentinel-core` + `sentinel-backend`) with a clean domain/infrastructure boundary.
- A Spring Boot 3 / Java 21 backend shell: configuration profiles, PostgreSQL + Flyway wiring, a global exception handler, baseline CORS and security configuration, and `GET /api/v1/status`.
- The first Flyway migration (`devices`, `device_tags`, `sensors` tables).
- A complete React + TypeScript + Vite + Tailwind frontend shell: persistent sidebar, header with a **live** backend connectivity indicator, and all eight navigation pages routed and rendering.

**Phase 2 — Java Core and Device Management:**
- A real, working domain model: `Device` (aggregate root) and `Sensor`, with encapsulated validation, lifecycle state transitions, and threshold evaluation — implemented in `sentinel-core` with **zero Spring/JPA dependency**.
- `DeviceManagementService` — a framework-free application service layer, unit tested against a hand-rolled in-memory repository fake with no mocking framework needed.
- Full JPA persistence (`DeviceEntity`/`SensorEntity`, `DeviceMapper`, `JpaDeviceRepositoryAdapter`) implementing sentinel-core's `DeviceRepository` port.
- A complete REST API for devices and sensors (list, register, get, update, rename, archive, enable, disable, add/remove sensor).
- Frontend device management: listing with search/filter/sort/pagination, a multi-sensor device registration form, and lifecycle actions (enable/disable/archive) — replacing Phase 1's placeholder `DevicesPage`.

**Phase 3 — Telemetry Engine and Virtual Device Simulator:**
- `TelemetryProcessingService` — the shared pipeline both the simulator and any future real-device ingestion use, with duplicate and out-of-order detection.
- `Simulation` — an explicit CREATED/RUNNING/PAUSED/STOPPED/FAILED state machine, with 8 built-in scenarios (normal operation, temperature spike, battery drain, disconnection, voltage instability, sensor malfunction, high-frequency, recovery) implemented as Strategy Pattern classes, selected via a Factory.
- `SimulationRunner` — a real `ScheduledExecutorService`-based concurrency engine: a bounded shared thread pool, `ConcurrentHashMap`-tracked scheduled tasks, per-simulation `AtomicLong` tick counters, graceful shutdown, and failure isolation (one simulation failing never crashes the others).
- A full REST API for simulation lifecycle and telemetry queries.
- Frontend: a real Simulator page (create/start/pause/resume/stop, live counters) and a real Telemetry page (device-filtered, paginated event history).

**Phase 4 — Monitoring, Device Health and Dashboard:**
- `DeviceHealthCalculator` — a documented, 6-factor, 100-point scoring formula (connectivity, recent telemetry, sensor status, battery, active anomalies and critical incidents). Every point is traceable to a named, explained factor — never an arbitrary percentage.
- `ConnectivityMonitor` — marks a device offline once it misses its heartbeat window, swept every 30 seconds by a Spring `@Scheduled` task.
- Aggregated telemetry queries (min/max/avg/count over a time window).
- A real, live fleet dashboard: online/offline counts and average health score are computed from actual device data, not hardcoded, and poll live.
- An expandable health breakdown on every device row, showing exactly why its score is what it is.

**Phase 5 — Anomaly Detection and Incident Management:**
- Deterministic, configurable rules for sensor thresholds, spikes, sustained violations, sensor range malfunctions, battery depletion, stale telemetry and missed heartbeats.
- Persisted anomalies correlate repeat readings by device/sensor/rule and collect occurrence counts and telemetry event references.
- Correlated incidents support acknowledgement, investigation, assignment, comments, resolution/reopening and a persistent activity timeline.
- New Incidents page with incident and anomaly severity/status filters, incident details, operator actions, comments, history and read-only detection-rule settings.
- Health scoring now allocates points to active anomaly and critical incident penalties.

**Phase 6 — Concurrency, Performance and Device Operations:**
- A bounded `ArrayBlockingQueue` and four managed telemetry workers process simulator readings with backpressure, duplicate/failure counters, latency averages, P95/P99 measurements, and graceful shutdown.
- Running simulations are reconciled and rescheduled after a backend restart.
- Framework-independent `DeviceCommand` lifecycle and JPA persistence support accepted, executed, failed, and timed-out simulated commands.
- Commands cover status, reporting interval, restart, sensor enable/disable, diagnostics, and simulation scenario changes.
- The Commands page provides real command submission, status history, diagnostics-style results, queue depth, worker count, and latency metrics.

**Phase 7 — Analytics, Security and Product Completion:**
- Stateless HS256 JWT authentication, first-admin bootstrap, BCrypt password storage, and `ADMIN`/`OPERATOR`/`VIEWER` authorization.
- Persisted API audit events, device status history, health snapshots, analytics windows, and role-aware account/analytics UI.
- Incident identity is derived from the authenticated account, not supplied by the browser.

**Phase 8 — Final Audit, Testing, Documentation and Release:**
- Added API, setup, simulator, testing, Java engineering, design-decision, interview, and handoff guides.
- Added frontend ESLint and recorded verification gaps as release blockers rather than claiming unrun checks passed.

Unit tests for the domain model, application services, and frontend UI, actually executed where this build environment allowed — see [Testing](#test-commands) below for exactly how and with what caveats.

## 3. Technology stack

| Layer | Technology |
|---|---|
| Backend language | Java 21 (LTS) |
| Backend framework | Spring Boot 3.3.4 (Web, Validation, Data JPA, Security, Actuator) |
| Build | Maven (multi-module), Maven Wrapper |
| Database | PostgreSQL 16, Flyway |
| Frontend | React 18, TypeScript, Vite, Tailwind CSS |
| Frontend data | TanStack React Query, React Router |
| Icons/charts | Lucide, Recharts (analytics and telemetry visualization) |
| Backend tests | JUnit 5, AssertJ, Mockito, Testcontainers (wired, used from Phase 2 onward) |
| Frontend tests | Vitest, React Testing Library |
| Infra | Docker Compose (PostgreSQL only) |

Full technology rationale: [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md).

## 4. Architecture overview

Sentinel is a **modular monolith**, not microservices. `sentinel-core` contains framework-independent domain logic (entities, value objects, domain exceptions, repository port interfaces). `sentinel-backend` integrates that core with Spring: REST controllers, JPA persistence adapters, security, and configuration. `sentinel-frontend` is a separate React SPA that talks to the backend over a versioned REST API. Full details, diagrams and rationale: [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md) and [docs/DATA_MODEL.md](docs/DATA_MODEL.md).

## 5. Project structure

```
sentinel/
├── pom.xml                        # Maven parent POM
├── sentinel-core/                 # Framework-independent domain module
│   └── src/main/java/com/sentinel/core/{device,sensor,exception}/
├── sentinel-backend/               # Spring Boot application module
│   └── src/main/java/com/sentinel/backend/{config,common,web}/
│   └── src/main/resources/{application*.yml, db/migration/}
├── sentinel-frontend/               # React + TypeScript + Vite frontend
│   └── src/{components,pages,lib,types,hooks}/
├── docs/
│   ├── phases/PHASE_1.md
│   ├── ARCHITECTURE.md
│   ├── DATA_MODEL.md
│   ├── ROADMAP.md
│   ├── IMPLEMENTATION_LOG.md
│   └── CLAUDE_PROJECT_GUIDE.md
├── scripts/
├── compose.yaml                    # Local PostgreSQL via Docker
└── .env.example
```

## 6. Prerequisites

- **Java 21** (JDK, not just JRE) — [Eclipse Temurin](https://adoptium.net/) recommended.
- **Maven** — or use the bundled Maven Wrapper (`mvnw.cmd` on Windows) once you add it (see [Known limitations](#current-limitations)).
- **Node.js 22.12+** and **npm** (Vitest 5 requirement).
- **Docker Desktop** (for PostgreSQL via Docker Compose) — or a local PostgreSQL 16 install.

## 7. Installation

```powershell
git clone <your-fork-url> sentinel
cd sentinel
copy .env.example .env
```

## 8. Environment variables

See [.env.example](.env.example) for the full list. The backend reads these via Spring's standard environment variable binding (e.g. `SENTINEL_DB_URL` → `spring.datasource.url`), configured in `sentinel-backend/src/main/resources/application.yml`.

## 9. Database startup (Windows PowerShell)

```powershell
docker compose up -d postgres
docker compose ps   # confirm the healthcheck passes
```

## 10. Backend startup (Windows PowerShell)

```powershell
# from the repo root; package avoids Maven's unresolved `spring-boot` prefix
mvn -pl sentinel-backend -am -DskipTests package
java -jar .\sentinel-backend\target\sentinel-backend.jar
```

Stop an already running backend that uses this JAR before rebuilding; Windows can keep the JAR locked while the process is active.

The backend starts on `http://localhost:8080`. Flyway runs the pending V1–V5 migrations automatically on startup. Set `SENTINEL_JWT_SECRET` to at least 32 UTF-8 bytes before starting the backend. See [Local Setup](docs/LOCAL_SETUP_GUIDE.md); Java does not automatically load the copied `.env` file. Verify with:

```powershell
curl http://localhost:8080/api/v1/status
```

## 11. Frontend startup (Windows PowerShell)

```powershell
cd sentinel-frontend
npm install
npm run dev
```

The frontend starts on `http://localhost:5173` and expects the backend at `http://localhost:8080` (override with `VITE_API_BASE_URL` in `sentinel-frontend/.env.local`).

## 12. Test commands

```powershell
# Backend (from repo root or sentinel-backend/)
mvn test

# Frontend
cd sentinel-frontend
npm test
```

**Verification note:** the full Maven suite passed (121 core and 19 backend tests) with `-Dnet.bytebuddy.experimental=true`; focused security/analytics tests (4), frontend tests (34), lint, TypeScript check, and production build passed. Flyway V1–V5 and Hibernate schema validation passed against local PostgreSQL. Analytics SQL and authenticated browser/API flows remain unverified. See [TESTING_GUIDE.md](docs/TESTING_GUIDE.md).


## 13. API documentation

OpenAPI/Swagger UI is not wired yet. The maintained route and role summary is in [API_DOCUMENTATION.md](docs/API_DOCUMENTATION.md). Routes include:

- `GET /api/v1/status` → `{ product, version, phase, serverTime }`
- `GET /api/v1/devices` → list all devices
- `POST /api/v1/devices` → register a new device
- `GET /api/v1/devices/{id}` → get one device (with its sensors)
- `PUT /api/v1/devices/{id}` → update description/location
- `PATCH /api/v1/devices/{id}/name` → rename
- `DELETE /api/v1/devices/{id}` → archive (not a hard delete — see `DeviceController` Javadoc)
- `POST /api/v1/devices/{id}/enable` / `.../disable` → lifecycle actions
- `GET /api/v1/devices/{id}/sensors` → list a device's sensors
- `POST /api/v1/devices/{id}/sensors` → add a sensor
- `DELETE /api/v1/devices/{id}/sensors/{sensorId}` → remove a sensor
- `POST /api/v1/simulations` → create a simulation for a device
- `GET /api/v1/simulations` (optional `?deviceId=`) → list simulations
- `DELETE /api/v1/simulations/history` → remove inactive simulation records (running and paused simulations are retained)
- `GET /api/v1/simulations/{id}` → get one simulation
- `POST /api/v1/simulations/{id}/start` / `.../pause` / `.../resume` / `.../stop` → lifecycle actions; stopping removes the simulation and its generated telemetry
- `POST /api/v1/simulations/{id}/scenario` → change a simulation's scenario
- `GET /api/v1/telemetry`, `GET /api/v1/devices/{id}/telemetry`, `GET /api/v1/sensors/{id}/telemetry` → paginated telemetry queries (`?page=`, `?pageSize=`)
- `DELETE /api/v1/telemetry` → permanently clear telemetry readings
- `GET /api/v1/sensors/{id}/telemetry/aggregate` (optional `?windowMinutes=`, default 60) → min/max/avg/count for a sensor over a time window
- `GET /api/v1/devices/{id}/health` → documented health score + factor breakdown for one device
- `GET /api/v1/fleet/summary` → live online/offline/pending counts and average health score across the active fleet
- `GET /api/v1/anomalies` (optional `deviceId`, `severity`, and `active` filters) → persisted anomaly detections
- `GET /api/v1/anomaly-rules` → active deterministic detection-rule settings
- `GET /api/v1/incidents` (optional `deviceId`, `severity`, and `status` filters), `GET /api/v1/incidents/{id}` → incidents and details
- `DELETE /api/v1/incidents` → permanently clear incidents, comments, and activity history
- `POST /api/v1/incidents/{id}/acknowledge`, `/investigate`, `/assign`, `/comments`, `/resolve`, `/reopen` → incident lifecycle and collaboration
- `POST /api/v1/devices/{id}/commands` → submit a simulated device command
- `GET /api/v1/devices/{id}/commands`, `GET /api/v1/commands/{id}` → command history and detail
- `GET /api/v1/operations/processing-metrics` → queue depth, worker count, throughput counters, and latency percentiles
- `POST /api/v1/auth/bootstrap`, `POST /api/v1/auth/login`, `GET /api/v1/auth/me` → initial administrator bootstrap and authentication
- `GET|POST /api/v1/auth/users`, `PATCH /api/v1/auth/users/{id}`, `GET /api/v1/audit-events` → administrator-only management
- `GET /api/v1/analytics?window=24h|7d|30d` → persisted fleet, telemetry, incident, anomaly, and health aggregates

## 14. Simulator instructions

1. Register a device with at least one sensor (Devices page).
2. Open the Simulator page and click "New Simulation."
3. Choose the device, a scenario (see the in-app description of each), and a generation interval in milliseconds (minimum 100ms). Optionally set a fixed random seed for reproducible runs.
4. Click Start. The simulation card shows live generated/processed/failed counters, updating every 2 seconds.
5. Pause/Resume/Stop as needed. View the resulting events, filterable by device, on the Telemetry page.

## 15. Screenshots

Visual references used to design this shell are described in [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md#visual-design-references). Product screenshots of the running app will be added as each phase's UI is completed.

## 16. Completed phases

- [x] **Phase 1** — Foundation and Product Shell ([docs/phases/PHASE_1.md](docs/phases/PHASE_1.md))
- [x] **Phase 2** — Java Core and Device Management ([docs/phases/PHASE_2.md](docs/phases/PHASE_2.md))
- [x] **Phase 3** — Telemetry Engine and Virtual Device Simulator ([docs/phases/PHASE_3.md](docs/phases/PHASE_3.md))
- [x] **Phase 4** — Monitoring, Device Health and Dashboard ([docs/phases/PHASE_4.md](docs/phases/PHASE_4.md))
- [x] **Phase 5** — Anomaly Detection and Incident Management ([docs/phases/PHASE_5.md](docs/phases/PHASE_5.md))
- [x] **Phase 6** — Concurrency, Performance and Device Operations ([docs/phases/PHASE_6.md](docs/phases/PHASE_6.md))
- [x] **Phase 7** — Analytics, Security and Product Completion ([docs/phases/PHASE_7.md](docs/phases/PHASE_7.md))
- [x] **Phase 8** — Final Audit, Testing, Documentation and Release ([docs/phases/PHASE_8.md](docs/phases/PHASE_8.md))

## 17. Current limitations

- **Physical hardware integration is planned, not implemented.** The Hardware Integration menu page is informational; see [the implementation specification](docs/PHYSICAL_HARDWARE_INTEGRATION.md) for the proposed secure ingestion and command-delivery work.
- **No Maven Wrapper committed yet.** Phases 1–4 were all built in a sandbox without access to Maven Central, so `mvnw`/`mvnw.cmd` could not be generated. Run `mvn -N io.takari:maven:wrapper -Dmaven=3.9.9` once, locally, to generate it.
- The Java 25 full-suite command requires Byte Buddy's experimental compatibility property; use JDK 21 for the normal non-experimental test path.
- Analytics SQL and authenticated browser/API flows remain unverified; the local PostgreSQL migration and Hibernate schema validation passed.
- A simulation persisted as `RUNNING` is rescheduled after backend startup; paused, stopped, and failed simulations are not restarted.
- The device registration form makes sequential API calls (one for the device, one per configured sensor) rather than a single combined call; a sensor-attach failure after device creation is surfaced explicitly to the user rather than hidden.
- Frontend dependencies were upgraded to patched React Router 7, Vite 7, Vitest 5, and jsdom 28 releases; `npm audit` reports no known vulnerabilities.

## License

Not yet decided — add a LICENSE file before any public release.
