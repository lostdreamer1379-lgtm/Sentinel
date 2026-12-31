# Sentinel

**Intelligent IoT Device Operations and Monitoring Platform.**

Sentinel lets operators register virtual IoT devices, configure sensors, simulate realistic telemetry, detect anomalies, and manage the resulting incidents through one operational dashboard. Java is the engineering core of the product: the domain model, concurrency engine, simulator and telemetry pipeline are all genuine Java engineering, not a thin layer between a frontend and a database.

> **Current status: Phase 4 — Monitoring, Device Health and Dashboard.** Device management, the telemetry pipeline, the virtual device simulator, and now a documented device health calculation with a real, live-updating fleet dashboard are implemented end to end. Anomaly detection, incidents, analytics, commands and authentication are not implemented yet — see [Current Limitations](#current-limitations) and [docs/ROADMAP.md](docs/ROADMAP.md).

## 1. Product introduction

Sentinel solves the operational problems that come with running a fleet of IoT devices: monitoring large numbers of devices, detecting disconnections and abnormal readings, avoiding alert storms, managing incidents end to end, and giving operators a single place to see fleet health. The full product vision, problem statement and philosophy are in [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md).

## 2. Current features (through Phase 2)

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
- `DeviceHealthCalculator` — a documented, 4-factor, 100-point scoring formula (connectivity, recent telemetry, sensor status, battery). Every point is traceable to a named, explained factor — never an arbitrary percentage.
- `ConnectivityMonitor` — marks a device offline once it misses its heartbeat window, swept every 30 seconds by a Spring `@Scheduled` task.
- Aggregated telemetry queries (min/max/avg/count over a time window).
- A real, live fleet dashboard: online/offline counts and average health score are computed from actual device data, not hardcoded, and poll live.
- An expandable health breakdown on every device row, showing exactly why its score is what it is.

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
| Icons/charts | Lucide, Recharts (charts arrive with real data in Phase 4) |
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
- **Node.js 20+** and **npm**.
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
cd sentinel-backend
mvn spring-boot:run
# or, from the repo root:
mvn -pl sentinel-backend -am spring-boot:run
```

The backend starts on `http://localhost:8080`. Flyway will run `V1__init_devices_and_sensors.sql` automatically on first startup. Verify with:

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

**Honesty note on backend tests:** the `sentinel-core` domain unit tests (JUnit 5 + AssertJ) and the `sentinel-backend` controller test are written and included, and the domain logic they cover was independently verified — see [docs/phases/PHASE_1.md](docs/phases/PHASE_1.md) for exactly how and why `mvn test` itself could not be executed in the environment Phase 1 was built in. Run `mvn test` yourself after cloning; it is expected to pass with normal Maven Central access, which this project's build environment did not have.

The frontend test suite (Vitest + React Testing Library) **was executed** in the build environment — 7/7 tests passing — and the frontend was also typechecked (`tsc -b`) and production-built (`vite build`) successfully.

## 13. API documentation

OpenAPI/Swagger UI is not wired yet. Live endpoints today:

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
- `GET /api/v1/simulations/{id}` → get one simulation
- `POST /api/v1/simulations/{id}/start` / `.../pause` / `.../resume` / `.../stop` → lifecycle actions
- `POST /api/v1/simulations/{id}/scenario` → change a simulation's scenario
- `GET /api/v1/telemetry`, `GET /api/v1/devices/{id}/telemetry`, `GET /api/v1/sensors/{id}/telemetry` → paginated telemetry queries (`?page=`, `?pageSize=`)
- `GET /api/v1/sensors/{id}/telemetry/aggregate` (optional `?windowMinutes=`, default 60) → min/max/avg/count for a sensor over a time window
- `GET /api/v1/devices/{id}/health` → documented health score + factor breakdown for one device
- `GET /api/v1/fleet/summary` → live online/offline/pending counts and average health score across the active fleet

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
- [ ] Phase 5 — Anomaly Detection and Incident Management
- [ ] Phase 6 — Concurrency, Performance and Device Operations
- [ ] Phase 7 — Analytics, Security and Product Completion
- [ ] Phase 8 — Final Audit, Testing, Documentation and Release

## 17. Current limitations

- **No Maven Wrapper committed yet.** Phases 1–4 were all built in a sandbox without access to Maven Central, so `mvnw`/`mvnw.cmd` could not be generated. Run `mvn -N io.takari:maven:wrapper -Dmaven=3.9.9` once, locally, to generate it.
- **`sentinel-backend` has still not been compiled or tested with real Spring/JPA dependencies, across four phases now.** Each phase has compiled its new backend code against a growing set of local stub annotations with `javac` (163 classes compiling cleanly as of Phase 4, including the `SimulationRunner` concurrency engine and a `@Scheduled` connectivity sweep), confirming type-correctness — but this is explicitly **not** a substitute for `mvn verify` against real Spring Boot: Hibernate mapping, transaction semantics, Spring bean wiring, JSON serialization, whether `ScheduledExecutorService`-based scheduling behaves correctly under concurrent load, and whether `@Scheduled`/`@EnableScheduling` actually fires on schedule, are all unverified. Run `mvn -pl sentinel-backend -am verify` yourself as the first real test — see [docs/phases/PHASE_4.md](docs/phases/PHASE_4.md) for the full explanation.
- No authentication yet — every endpoint is open (`SecurityConfig` permits all requests). This is intentional until Phase 7; see the Javadoc on `SecurityConfig`.
- **Simulations do not survive a backend restart.** `SimulationRunner`'s scheduled tasks are in-memory only; a simulation left `RUNNING` in the database when the backend restarts will not automatically resume ticking.
- No anomaly, incident or command data exists yet — those pages remain explicit empty states. Devices, simulations, telemetry, and device health now show real data.
- **`DeviceHealthCalculator`'s formula intentionally sums to 100 using only 4 of the 6 factors the original product brief lists** — active-anomaly and critical-incident penalties await Phase 5's `Anomaly`/`Incident` entities, and the formula will be rebalanced (not just extended) when those arrive. See that class's Javadoc.
- The device registration form makes sequential API calls (one for the device, one per configured sensor) rather than a single combined call; a sensor-attach failure after device creation is surfaced explicitly to the user rather than hidden.
- Charted telemetry trends on the dashboard remain an honest empty state — the aggregate data endpoint exists (`GET /api/v1/sensors/{id}/telemetry/aggregate`), but the multi-sensor charting UI is a planned refinement, not yet built.
- `npm audit` reports a `high` severity advisory range against `react-router-dom` 6.x that is only fully resolved by a v7 major upgrade; this project ships the latest 6.x patch release instead of forcing a breaking major bump unreviewed. Revisit during Phase 7's security hardening pass.

## License

Not yet decided — add a LICENSE file before any public release.
