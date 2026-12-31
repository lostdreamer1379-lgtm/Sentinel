# Sentinel — Implementation Log

Append-only log of what was actually implemented, batch by batch, and how it was verified. "Verified" means executed, not merely written — see each entry for exactly what ran and what could not run in this environment.

---

## Phase 1 — Foundation and Product Shell

### Batch 1 — Maven multi-module skeleton + `sentinel-core` domain model

**Implemented:**
- Root parent POM (`pom.xml`) with dependency management for Spring Boot BOM, JUnit, Mockito, AssertJ, Testcontainers.
- `sentinel-core` module: `DeviceId`, `SensorId` (value objects), `DeviceStatus`, `DeviceType`, `MetricType`, `SensorDataType` (enums), `DomainException` hierarchy (`InvalidDomainStateException`, `EntityNotFoundException`, `IllegalStateTransitionException`), `Sensor` (entity with threshold validation and evaluation logic), `Device` (aggregate root with sensor composition and lifecycle state machine), `DeviceRepository` (port interface).
- JUnit 5 + AssertJ test suites: `SensorTest` (10 scenarios), `DeviceTest` (13 scenarios).

**Verified:**
- `mvn test` could **not** be run: this sandbox's network egress allowlist includes `pypi.org`, `npmjs.org`, `crates.io`, and GitHub-related domains, but **not** `repo.maven.apache.org` / Maven Central. `mvn -pl sentinel-core -am test` failed at dependency resolution for `org.junit:junit-bom` before any test could execute.
- Installed a full JDK (`openjdk-21-jdk-headless`, a local apt package, not from Maven Central) and compiled every `sentinel-core` main source file directly with `javac --release 21` — **compiled successfully, zero errors**.
- Because the real JUnit test suite could not run, wrote a dependency-free standalone harness (`DomainVerificationHarness`, not shipped in the final project — scratch-only) mirroring all 23 scenarios from `SensorTest` + `DeviceTest`, compiled and executed it directly with `java`.
- **First run: 22/23 passed, 1 failed.** The failing scenario (`sensorRejectsEqualThresholds`) exposed a real bug: the threshold-equality check in `Sensor.validate()` was nested inside an outer `if` condition (`warningThreshold > criticalThreshold`) that made the equality branch unreachable dead code — a sensor with `warningThreshold == criticalThreshold` was incorrectly accepted.
- Fixed `Sensor.validate()` to check the equality condition unconditionally, independent of ordering direction. Recompiled and reran the harness: **23/23 passed.**
- This is recorded here, not glossed over, because it is exactly the kind of bug that "never claim tests passed without executing them" (Section 12 of the product brief) exists to catch — the code *looked* correct on read-through and only the actual execution caught the dead branch.

**Known gap carried forward:** the real JUnit/AssertJ suite (`SensorTest.java`, `DeviceTest.java`) is what ships in the repository and is what Phase 2 onward should run via `mvn test` on a machine with normal Maven Central access — it was not itself executed, only its scenarios, reproduced in a throwaway harness. Re-running `mvn test` should be the literal first command of Phase 2.

### Batch 2 — `sentinel-backend` Spring Boot shell

**Implemented:**
- `sentinel-backend` POM with Spring Boot starters (Web, Validation, Data JPA, Security, Actuator), Flyway, PostgreSQL driver, Testcontainers.
- `SentinelApplication` (entry point), `application.yml` + `application-local.yml` + `application-test.yml` profiles.
- `V1__init_devices_and_sensors.sql` — first Flyway migration (`devices`, `device_tags`, `sensors` tables).
- `GlobalExceptionHandler` + `ApiError` — translates `sentinel-core` domain exceptions to uniform HTTP error responses.
- `CorsProperties` + `WebConfig` — externalized CORS configuration for the frontend dev server.
- `SecurityConfig` — baseline permissive security (documented as temporary; full auth is Phase 7).
- `StatusController` + `PlatformStatusResponse` — the one real, live `/api/v1/status` endpoint.
- `StatusControllerTest` — MockMvc standalone test.

**Verified:**
- Could not run `mvn test` or `mvn compile` for the same Maven Central access reason as Batch 1 — this was confirmed again rather than assumed.
- Every source file was written and reviewed carefully against Spring Boot 3.3.x / Spring Security 6.x APIs from training knowledge (e.g. `AbstractHttpConfigurer::disable`, the current lambda-DSL `SecurityFilterChain` style), but **this module's compilation has not been directly verified in this environment** — this is flagged explicitly in README.md's Current Limitations rather than left implicit.
- **Action for whoever picks this up next:** run `mvn -pl sentinel-backend -am verify` as the first step of continuing this project, before writing any new backend code, to catch anything this gap missed.

### Batch 3 — `sentinel-frontend` shell

**Implemented:**
- Vite + React 18 + TypeScript + Tailwind project scaffold, with design tokens matching the product brief's palette.
- Layout: `Sidebar` (collapsible, all 8 nav items), `Header` (live backend connectivity indicator via `usePlatformStatus`), `AppShell`.
- UI primitives: `Card`/`CardHeader`, `EmptyState`, `StatusDot`.
- 8 routed pages: `DashboardPage` (live platform status + honest empty states for fleet data), `DevicesPage`, `SimulatorPage`, `TelemetryPage`, `IncidentsPage`, `AnalyticsPage`, `CommandsPage` (all via shared `PlaceholderPage`), `SettingsPage` (real config display).
- `src/lib/api.ts` typed fetch client, `src/lib/status.ts`, `src/hooks/usePlatformStatus.ts`.
- Vitest + React Testing Library tests: `EmptyState.test.tsx` (3 tests), `StatusDot.test.tsx` (4 tests).

**Verified — this module's full toolchain ran successfully, for real, in this environment** (npm registry access was available):
- `npm install` — 279 packages installed cleanly.
- `npx vitest run` — **7/7 tests passed.**
- `npx tsc -b` — typecheck passed with zero errors (after adding the missing `@types/node` dependency, caught by this exact step).
- `npx vite build` — production build succeeded (224.57 kB JS, 11.48 kB CSS, gzipped 70.86 kB + 3.11 kB).
- `npm audit` — flagged 8 advisories; `react-router-dom` bumped from `^6.26.2` to `^6.30.6` (latest 6.x patch) to address what could be fixed without a breaking v7 major upgrade. Remaining advisories (dev-tooling: esbuild dev server, vitest's `@vitest/mocker`; and one `react-router` range that only fully resolves on v7) are documented in README.md's Current Limitations rather than silently force-upgraded.

### Batch 4 — Documentation

**Implemented:** README.md, this file, docs/ARCHITECTURE.md, docs/DATA_MODEL.md, docs/ROADMAP.md, docs/CLAUDE_PROJECT_GUIDE.md, docs/phases/PHASE_1.md, .env.example, compose.yaml, .gitignore.

---

## Phase 2 — Java Core and Device Management

### Batch 1 — `sentinel-core` application service layer

**Implemented:**
- `RegisterDeviceCommand`, `RegisterSensorCommand` — framework-free command objects (input DTOs) for the service layer.
- `DeviceManagementService` — orchestration service depending only on `DeviceRepository` (the domain port), handling cross-aggregate concerns (device name uniqueness) that no single `Device` instance could check about itself, while delegating every single-aggregate invariant to `Device`/`Sensor` themselves.
- `InMemoryDeviceRepository` (test-only) — hand-rolled fake implementing `DeviceRepository`, demonstrating the direct payoff of the port/adapter boundary: zero mocking framework needed to unit test orchestration logic.
- `DeviceManagementServiceTest` — 12 scenarios (registration, uniqueness conflict, get/not-found, rename conflict/no-op, sensor add/remove, lifecycle, active-device filtering).

**Verified:**
- Same Maven Central constraint as Phase 1 — confirmed again (re-ran `mvn -pl sentinel-core -am test`, same `Unknown host repo.maven.apache.org` failure) rather than assumed still true.
- `javac --release 21` compiled all of `sentinel-core`'s main sources (16 files) cleanly, zero errors.
- Extended the Phase 1 standalone harness (`DomainVerificationHarness`, scratch-only, not shipped) with all 12 `DeviceManagementService` scenarios, reusing a second in-memory fake (`InMemoryDeviceRepositoryForHarness`, needed only because the harness can't reach the test-source package-private fake). **Result: 35/35 scenarios passed** (23 carried over from Phase 1 + 12 new) on the first run — no bug found this time, unlike Phase 1's threshold-equality catch.

### Batch 2 — `sentinel-backend` JPA entities and repository adapter

**Implemented:**
- `DeviceEntity`, `SensorEntity` — JPA entities mapping onto the `devices`/`device_tags`/`sensors` tables from Phase 1's `V1__init_devices_and_sensors.sql`. Deliberately separate classes from the domain `Device`/`Sensor` (no JPA annotations leak into sentinel-core).
- `DeviceStatusJpa`, `DeviceTypeJpa`, `MetricTypeJpa`, `SensorDataTypeJpa` — JPA-side mirror enums, translated to/from the domain enums via explicit (non-reflective) `switch` expressions in `DeviceMapper`, so a renamed constant on either side is a compile error, not a silent runtime mismatch.
- `DeviceMapper` — bidirectional domain ⇄ entity conversion.
- `SpringDataDeviceRepository` — package-private Spring Data JPA interface, invisible outside the `device` package.
- `JpaDeviceRepositoryAdapter` — implements sentinel-core's `DeviceRepository` port on top of `SpringDataDeviceRepository` + `DeviceMapper`.
- `TransactionalDeviceManagementService` — thin `@Service` wrapper applying `@Transactional` (including `readOnly = true` for queries) around the framework-free `DeviceManagementService`, keeping transaction boundary decisions out of sentinel-core.

**Verified — with an important caveat on method:**
- Real Spring/JPA jars remained unreachable (Maven Central still blocked). Rather than leave this code entirely uncompiled as in Phase 1, wrote ~250 lines of minimal local stub annotation/interface definitions (`jakarta.persistence.*`, `jakarta.validation.constraints.*`, `org.springframework.stereotype.*`, `org.springframework.data.jpa.repository.JpaRepository`, `org.springframework.transaction.annotation.Transactional`, a subset of `org.springframework.web.bind.annotation.*`, `ResponseEntity`/`HttpStatus`) — enough for `javac` to parse the real annotations as valid Java syntax with correct attribute names, without providing any actual runtime behavior.
- Compiled the real `sentinel-core` + these stubs + the real `sentinel-backend/device` package together with `javac --release 21`. **Result: zero compilation errors** — every hand-written file (`DeviceEntity`, `SensorEntity`, `DeviceMapper`, `JpaDeviceRepositoryAdapter`, `TransactionalDeviceManagementService`, `DeviceController`, all DTOs) is type-correct against real `sentinel-core` method signatures.
- **This is explicitly not proof of correct runtime behavior.** It does not verify Hibernate mapping correctness, transaction semantics, Spring bean wiring, or JSON serialization — only that the Java is syntactically and type-level sound. Framed honestly: this catches a meaningful class of errors (wrong method names, wrong types, wrong generic parameters, unreachable switch branches) that a pure read-through would miss, at zero cost of false confidence about the things it doesn't test.
- Did **not** extend this stubbing to the `web`/`config`/`common` packages from Phase 1 (unchanged this phase) — stopped once the stub maintenance cost started exceeding the signal it provided (`MethodArgumentNotValidException`'s nested `BindingResult`/`FieldError` types). Judgment call to stop rather than keep adding speculative stubs.
- Wrote `DeviceControllerTest` (MockMvc standalone + Mockito mock of `TransactionalDeviceManagementService`) covering registration success/validation-failure/duplicate-name, get-by-id not-found, list, and archive — **not executed**, for the same Maven Central reason, but included because it is exactly the test that should run first on a machine with real access.

### Batch 3 — Frontend: device management UI

**Implemented:**
- `src/lib/devices.ts` — typed API client for all device/sensor endpoints.
- `src/hooks/useDevices.ts` — React Query hooks (`useDevices`, `useDevice`, `useRegisterDevice`, `useDeviceLifecycleActions`, `useAddSensor`, `useRemoveSensor`) with cache invalidation wired to mutations.
- `DeviceStatusBadge`, `FormField`, `Modal`, `Button` — new reusable UI primitives.
- `sensor-draft.ts` — pure helper functions (`parseOptionalNumber`, `createEmptySensorDraft`) plus metric-type/device-type option lists.
- `SensorDraftRow`, `DeviceRegistrationForm` — multi-sensor device registration flow (device created first, then each configured sensor attached via sequential API calls, with explicit partial-failure messaging if a sensor attach fails after the device itself succeeded).
- `DeviceTable` — client-side search, status filter, sortable columns (name/status/updated), pagination, and a row action menu (enable/disable/archive) with a confirmation prompt on archive.
- `DevicesPage` rewritten from Phase 1's placeholder to the real listing + registration flow.

**Verified — fully executed, real npm registry access available:**
- `npx tsc -b` — typecheck passed, zero errors, on the first attempt after this batch's additions.
- `npx vitest run` — **19/19 tests passed** (12 new: 5 for `DeviceStatusBadge`, 7 for the `sensor-draft` helpers; 7 carried over from Phase 1).
- `npx vite build` — production build succeeded (248.00 kB JS / 76.69 kB gzipped, up from Phase 1's 224.57 kB / 70.86 kB — the growth is the new device management UI).

---

## Phase 7 — Analytics, Security and Product Completion

**Implemented:**
- Added stateless HS256 JWT authentication, BCrypt password storage, first-admin bootstrap, account management, role-based authorization, and JSON security errors.
- Added API audit events, device status history, periodic health snapshots, analytics queries, and role-aware frontend account/analytics workflows.
- Removed client-provided incident actor and comment-author fields; the backend derives identity from the authenticated JWT.
- Added `.env.example` guidance for the required JWT secret and updated the status endpoint to report Phase 8.

**Verified:**
- `mvn -pl sentinel-backend -am -DskipTests compile` — passed.
- Targeted `SecurityConfigTest` and `AnalyticsWindowTest` — 4 tests passed.
- Frontend tests — 34 passed; `npm run build` and `npm run lint` passed.
- The full Maven test run passed all 121 core and 19 backend tests with `-Dnet.bytebuddy.experimental=true`; the normal JDK 21 path avoids the Java 25 Mockito/Byte Buddy compatibility workaround.
- Flyway V1–V5 and Hibernate schema validation passed against local PostgreSQL; analytics SQL still needs an authenticated request with representative data.

---

## Phase 8 — Final Audit, Testing, Documentation and Release

**Implemented:** added API, local setup, simulator, test, Java engineering, engineering decision, interview, and local handoff guides; reconciled stale Phase 6/7 status claims; added frontend ESLint configuration; upgraded React Router, Vite, Vitest, and jsdom to patched releases.

**Release gates, not claimed as passed:** authenticated analytics queries and end-to-end browser/API workflows. Flyway V1–V5 and Hibernate schema validation passed against local PostgreSQL. The full Maven test suite passed with Java 25 Byte Buddy experimental compatibility enabled; `npm audit` reports zero known vulnerabilities. Details and commands are in `docs/LOCAL_HANDOFF.md` and `docs/TESTING_GUIDE.md`.

---

## Phase 3 — Telemetry Engine and Virtual Device Simulator

### Batch 1 — `sentinel-core` telemetry domain

**Implemented:**
- `TelemetryEventId`, `TelemetrySource` — value object and provenance enum.
- `TelemetryEvent` — immutable domain entity (no mutators; a correction is a new event, not an edit) separating event time from ingestion time, validating finite values and plausible timestamps, with `isOutOfOrder` for delayed/out-of-order detection.
- `TelemetryQuery`, `TelemetryPage` — filter/pagination request and response shapes for historical queries.
- `TelemetryRepository` — persistence port.
- `TelemetryProcessingResult` — a sealed interface (`Accepted`, `Duplicate`, `AcceptedOutOfOrder`, `UnknownDevice`, `UnknownSensor`, `Rejected`) modeling every outcome the product brief's Section 5.3 processing stages call for as a first-class, non-exceptional result rather than an exception per case.
- `TelemetryProcessingService` — the shared pipeline mandated by Section 5.2: verifies device/sensor, validates the reading, detects duplicates and out-of-order events, and persists. This is the one and only path both the simulator (Batch 3) and any future real-device ingestion will use.
- Tests: `TelemetryEventTest` (8 scenarios), `TelemetryProcessingServiceTest` (9 scenarios), `InMemoryTelemetryRepository` (test fake).

**Verified:**
- Maven Central still unreachable (checked again before starting this phase, not assumed from Phase 1/2's findings).
- `javac --release 21` compiled all of `sentinel-core` cleanly after this batch.
- Extended the standalone harness with a new `TelemetryVerificationHarness` (17 scenarios covering all 8 `TelemetryEventTest` cases + 9 `TelemetryProcessingServiceTest` cases). **17/17 passed, first run.**
- Re-ran the Phase 1/2 device harness alongside it to confirm no regression: still 35/35.

### Batch 2 — `sentinel-core` simulation domain, state machine, and Strategy/Factory patterns

**Implemented:**
- `SimulationId`, `SimulationStatus` (explicit CREATED/RUNNING/PAUSED/STOPPED/FAILED state machine, STOPPED and FAILED terminal), `ScenarioType` (8 built-in scenarios).
- `SimulationScenario` — the Strategy interface (product brief Section 2.2) for "how do I compute the next reading," taking the sensor (so a scenario can reference its own configured thresholds rather than hardcoded numbers) and a tick index (for time-based behavior).
- 8 scenario implementations: `NormalOperationScenario`, `TemperatureSpikeScenario`, `BatteryDrainScenario`, `DeviceDisconnectionScenario`, `VoltageInstabilityScenario`, `SensorMalfunctionScenario`, `HighFrequencyTelemetryScenario`, `RecoveryScenario` — each documented with why its specific generation algorithm earns its place as a distinct Strategy.
- `ScenarioFactory` — the Factory Pattern (Section 2.2) constructing and sharing one stateless instance of each scenario.
- `Simulation` — the aggregate owning the state machine's transition rules (`start`/`pause`/`resume`/`stop`/`fail`, each validated) and running counters (`generatedCount`/`processedCount`/`failedCount`), explicitly *not* owning any actual scheduling (that is Batch 3's `SimulationRunner`, in sentinel-backend) — the same domain/infrastructure split as `Device`/`DeviceManagementService`.
- `SimulationRepository`, `CreateSimulationCommand`, `SimulationManagementService` — following `DeviceManagementService`'s exact shape: framework-free, verifies the target device exists/is active/has sensors before allowing simulation creation (a cross-aggregate check neither `Device` nor `Simulation` alone could make).
- Tests: `SimulationTest` (16 scenarios), `ScenarioTest` (9 scenarios), `SimulationManagementServiceTest` (6 scenarios), `InMemorySimulationRepository` (test fake).

**Verified:**
- `javac --release 21` compiled cleanly.
- New `SimulationVerificationHarness` (30 scenarios: entity lifecycle, scenario strategies, factory completeness, service orchestration). **30/30 passed, first run** — no bugs caught this time.
- Combined total across all three harnesses at this point: 35 + 17 + 30 = **82/82 scenarios passing**.

### Batch 3 — `sentinel-backend` concurrency engine and persistence

**Implemented:**
- JPA entities/mappers/adapters for `TelemetryEvent` (`TelemetryEventEntity`, indexed on `(sensor_id, event_timestamp)` and `(device_id, event_timestamp)` — the hottest query path in the system, hit on every single simulation tick) and `Simulation` (`SimulationEntity`), following the exact same domain/entity/mapper/adapter split as Phase 2's device package.
- `SimulationRunner` — the concurrency engine. Uses a single shared, bounded `ScheduledExecutorService` (pool size 8, named daemon threads) rather than a thread per simulation, specifically to satisfy the product brief's "Never create unlimited background threads" rule (Section 15). Tracks each simulation's `ScheduledFuture` in a `ConcurrentHashMap` (safe concurrent start/stop from different HTTP request threads) and each simulation's tick counter in an `AtomicLong` per entry. Implements graceful shutdown via `@PreDestroy` (cancel all tasks, bounded `awaitTermination`, `shutdownNow` fallback) and failure isolation (every `Throwable` from one simulation's tick is caught and marks only that simulation `FAILED`, never propagated into the shared executor) — the literal implementation of "One simulation failure must not crash the entire application."
- `TransactionalSimulationService` — coordinates the framework-free `SimulationManagementService` (persisted domain state) with `SimulationRunner` (in-memory scheduling), always transitioning domain state first so a rejected transition never leaves an orphaned scheduled task.
- `SimulationController`, `TelemetryController` — REST APIs for the full simulation lifecycle contract from Section 8, plus a scenario-change endpoint, and the three telemetry query endpoints (`/api/v1/telemetry`, `/api/v1/devices/{id}/telemetry`, `/api/v1/sensors/{id}/telemetry`), all three delegating to one shared `TelemetryQueryService`.
- `V2__simulations_and_telemetry.sql` — second Flyway migration (`simulations`, `telemetry_events` tables); cross-checked by hand against both entities' `@Column` mappings for consistency, since Hibernate's `ddl-auto` stays `validate` and will never auto-generate or auto-correct a mismatch.

**Verified — same stub-compilation method as Phase 2's device package, extended:**
- Maven Central still unreachable. Added roughly a dozen more stub types this phase (`@Index`, `@Min`, SLF4J `Logger`/`LoggerFactory`, `jakarta.annotation.PreDestroy`, Spring Data `Page`/`PageRequest`/`Pageable`, `@RequestParam`, `@Configuration`/`@Bean`) to the Phase 2 stub set.
- Compiled `sentinel-core` + all stubs + the real `device`, `telemetry`, and `simulation` backend packages together with `javac --release 21`. **Result: zero compilation errors, 145 class files produced** — including `SimulationRunner`, by a wide margin the most concurrency-heavy and structurally complex class in the project so far (nested sealed-interface pattern matching in `recordOutcome`, `ConcurrentHashMap`/`AtomicLong`/`ScheduledExecutorService` usage, `@PreDestroy` lifecycle).
- Restating the caveat from Phase 2 because it is now more important, not less: this confirms type-correctness only. It does **not** verify that `scheduleAtFixedRate` actually behaves as intended under load, that `@PreDestroy` fires correctly in a real Spring context, that the JPA mappings round-trip correctly against real PostgreSQL, or that the REST endpoints serialize correctly. `SimulationControllerTest` (MockMvc + Mockito, 4 scenarios) was written but not executed, for the same reason as `DeviceControllerTest` in Phase 2.
- Cross-checked both new JPA entities' `@Column` name mappings against `V2__simulations_and_telemetry.sql` by hand (grep-based comparison) to catch a mismatch Hibernate's `validate` mode would otherwise only surface at application startup against a real database — found no mismatches.

### Batch 4 — Frontend: Simulator and Telemetry pages

**Implemented:**
- `src/lib/simulations.ts`, `src/hooks/useSimulations.ts` (polls every 2s so live counters update without manual refresh), `src/lib/telemetry.ts`, `src/hooks/useTelemetry.ts` (polls every 3s).
- `SimulationStatusBadge`, `scenario-meta.ts` (display labels/descriptions for all 8 scenarios), `CreateSimulationForm` (device + scenario + interval + optional deterministic seed), `SimulationCard` (live generated/processed/failed counters, start/pause/resume/stop controls gated by current status).
- `SimulatorPage` rewritten from Phase 1's placeholder to the real creation flow + live simulation list.
- `TelemetryPage` rewritten from Phase 1's placeholder to a real device-filtered, paginated telemetry event table (per-sensor filtering and aggregated charts deliberately deferred to Phase 4, which will need the same aggregation queries for device health and the dashboard — building one shared query layer then rather than a first pass here that Phase 4 would likely rework).
- Updated `DashboardPage`'s telemetry empty-state copy and the backend's `StatusController` version/phase strings, both of which had gone stale referencing "Phase 3" as still-future.

**Verified — fully executed:**
- `npx tsc -b` — zero errors.
- `npx vitest run` — **28/28 tests passed** (9 new: 5 for `SimulationStatusBadge`, 4 for `scenario-meta`; 19 carried over).
- `npx vite build` — production build succeeded (260.32 kB JS / 79.20 kB gzipped, up from Phase 2's 248.00 kB / 76.69 kB).

---

## Phase 4 — Monitoring, Device Health and Dashboard

### Batch 1 — `sentinel-core` device health calculation

**Implemented:**
- `DeviceHealth` + `DeviceHealth.HealthFactor` — the explainable result type. Every point gained or lost traces to a named, explained factor; the product brief's Section 5.4 "do not produce arbitrary health percentages" rule is enforced structurally (the constructor rejects an out-of-range score; each factor validates its own points against its own maxPoints).
- `DeviceHealthCalculator` — the documented scoring formula: Connectivity (40 pts, from `DeviceStatus`), Recent Telemetry (25 pts, linear decay between a 5-minute fresh window and a 30-minute stale window), Sensor Status (20 pts, fraction of enabled sensors), Battery (15 pts, lowest reading among any `BATTERY_PERCENTAGE` sensors, full credit if none configured). Explicitly documents, in its own Javadoc, that anomaly/incident inputs from the brief's Section 5.4 are an honest Phase 5 gap, not a bug — and that the formula will be rebalanced, not patched, when those inputs arrive.
- Tests: `DeviceHealthCalculatorTest` — 13 scenarios across all four factors plus overall-score invariants.

**Verified:**
- Maven Central re-confirmed unreachable before starting this phase (checked again, not assumed).
- `javac --release 21` compiled cleanly.
- New `HealthVerificationHarness` (13 scenarios at this point) executed with plain `java`. **13/13 passed, first run.**

---

### Batch 2 — `sentinel-core` connectivity monitor

**Implemented:**
- `ConnectivityMonitor` — framework-free sweep logic marking an `ONLINE` device `OFFLINE` once it misses its heartbeat window (default 2 minutes, deliberately shorter than the health calculator's 30-minute telemetry staleness window — see its Javadoc for why going offline is a stronger claim than merely scoring lower on one factor). This is the class that gives Phase 3's `DeviceDisconnectionScenario` something to actually exercise: a simulation running that scenario stops advancing `lastSeenAt`, which this sweep now detects.
- Tests: `ConnectivityMonitorTest` — 5 scenarios (stale device marked offline, recent heartbeat untouched, PENDING device untouched, already-OFFLINE not re-transitioned, DISABLED/ARCHIVED ignored).

**Verified:**
- `javac --release 21` compiled cleanly. Harness extended to 18 scenarios (13 health + 5 connectivity). **18/18 passed, first run.**

### Batch 3 — `sentinel-core` aggregated telemetry queries

**Implemented:**
- `TelemetryAggregate` — min/max/avg/count over a time window, with an explicit `empty()` factory for "no data in this window" rather than null/exception, since that's a normal outcome for a quiet sensor.
- Added `aggregate(SensorId, Instant, Instant)` to the `TelemetryRepository` port (Phase 3's deliberately deferred "Aggregations" requirement from Section 5.3), implemented in `InMemoryTelemetryRepository`.
- Tests: `TelemetryAggregateTest` — 3 scenarios (empty window, correct min/max/avg/count, exclusion of out-of-window readings).

**Verified:**
- `javac --release 21` compiled cleanly (confirming the new port method propagated correctly to all implementers, including the sentinel-backend adapter in Batch 5 below). Telemetry harness extended from 17 to 20 scenarios. **20/20 passed.**

### Batch 4 — `sentinel-core` monitoring orchestration service

**Implemented:**
- `DeviceMonitoringService` — framework-free orchestration (same shape as `DeviceManagementService`/`SimulationManagementService`): assembles the `Map<SensorId, TelemetryEvent>` input `DeviceHealthCalculator` needs by querying `findLatestForSensor` once per sensor, exposes `getDeviceHealth` (single device) and `getFleetHealth` (all active devices).
- `DeviceMonitoringService.FleetStatusCounts` + `getFleetStatusCounts()` — a deliberate design correction made during this batch: an earlier draft of the backend's `HealthController` (see Batch 5) initially hardcoded online/offline/pending counts to 0 in a fleet summary endpoint, with a comment explaining why deriving them from `DeviceHealth`'s factor points would be fragile — but then left the hardcoded zeros in place instead of actually fixing it. Caught on review before compiling it, not after: added this dedicated query method so the fleet summary's connectivity breakdown comes from each device's real `DeviceStatus`, never a placeholder. This is exactly the kind of mistake the project's "never hardcode device statistics" rule (Section 15) exists to catch, and it's recorded here rather than quietly fixed and forgotten.
- Tests: `DeviceMonitoringServiceTest` — 3 scenarios (not-found propagation, telemetry assembly, archived-device exclusion from fleet health).

**Verified:**
- `javac --release 21` compiled cleanly. Harness extended to 21 scenarios. **21/21 passed.**
- **Running total across all four domain harnesses: 35 + 20 + 30 + 21 = 106/106 scenarios passing.**

### Batch 5 — `sentinel-backend` scheduling, persistence, and REST APIs

**Implemented:**
- `JpaTelemetryRepositoryAdapter.aggregate(...)` — implements the new port method against PostgreSQL via an indexed `findAllBySensorIdAndEventTimestampBetween` query, computing min/max/avg in application code rather than a native aggregate query (see the adapter's inline comment for why: simplicity and consistency with the in-memory fake at this project's scale, revisitable later without touching anything else if telemetry volume ever makes it a real bottleneck).
- `ConnectivityMonitorScheduler` — drives `ConnectivityMonitor.sweep()` every 30 seconds via Spring's `@Scheduled`, deliberately *not* reusing `SimulationRunner`'s hand-rolled `ScheduledExecutorService` pattern — see its Javadoc for why `@Scheduled` (one fixed task, one fixed schedule) is the right tool here while `SimulationRunner`'s dynamic per-simulation scheduling genuinely needed something `@Scheduled` can't express.
- `HealthBeanConfig` — wires `DeviceHealthCalculator`, `DeviceMonitoringService`, `ConnectivityMonitor` as beans and declares `@EnableScheduling`.
- `HealthController` — `GET /api/v1/devices/{id}/health` and `GET /api/v1/fleet/summary`, the latter using the corrected `FleetStatusCounts` from Batch 4.
- Added `GET /api/v1/sensors/{id}/telemetry/aggregate` to `TelemetryController`.
- No new Flyway migration this phase — health is computed fresh on every request from existing device/telemetry data, never itself persisted.

**Verified — same stub-compilation method as Phases 2–3:**
- Added `@Scheduled`/`@EnableScheduling` stubs to the existing stub set.
- Compiled `sentinel-core` + all stubs + the real `device`, `telemetry`, `simulation`, and new `health` backend packages together. **Result: zero compilation errors, 163 class files** (up from Phase 3's 145).
- Same restated caveat: type-correctness only. Whether `@Scheduled(fixedDelay = 30_000)` actually fires every 30 seconds in a real Spring context, whether the aggregate query performs acceptably against real PostgreSQL, and whether `@EnableScheduling` correctly activates scheduling application-wide are all unverified — now a **fourth phase** of backend code that has never run against real Spring/JPA. `HealthControllerTest` (4 scenarios, MockMvc + Mockito) was written but not executed, same reason as the two controller tests before it.

### Batch 6 — Frontend: real dashboard data

**Implemented:**
- `src/lib/health.ts`, `src/hooks/useHealth.ts` (polls every 5s).
- `DashboardPage` rewritten: online/offline counts and average health score now come from `GET /api/v1/fleet/summary` (real data, polled live); the device status list shows real registered devices with real status badges. The only remaining honest empty states are "Active Alerts" (needs Phase 5's anomaly detection) and charted telemetry trends (needs aggregated multi-sensor charting, a planned refinement rather than this phase's scope).
- `DeviceHealthBreakdown` — an expandable row in `DeviceTable` (Devices page) showing every health factor with its point value and plain-language explanation, directly rendering `DeviceHealthCalculator`'s documented output rather than a client-side guess.

**Verified — fully executed:**
- `npx tsc -b` — zero errors.
- `npx vitest run` — **28/28 tests passed** (no new frontend unit tests this batch; the new UI is thin composition over already-tested primitives, so additional component tests would have mostly re-tested React Query/fetch wiring rather than new logic — judgment call, not an oversight).
- `npx vite build` — production build succeeded (263.12 kB JS / 79.79 kB gzipped, up slightly from Phase 3's 260.32 kB / 79.20 kB).

---

## Phase 5 — Anomaly Detection and Incident Management

**Implemented:**
- Added framework-independent anomaly/incident entities, IDs, rule and lifecycle enums, query/repository ports, detection configuration, and application services to `sentinel-core`.
- Added deterministic rules for configured sensor thresholds, spikes, sustained violations, sensor range malfunctions, battery depletion, stale telemetry, and missed heartbeats. Repeat detections correlate by device/sensor/rule and retain counts and telemetry-event references.
- Wired the detector to accepted in-order telemetry and a scheduled stale/missed-heartbeat sweep. Added configurable `sentinel.anomaly-detection` settings and `GET /api/v1/anomaly-rules`.
- Added incident creation/correlation, escalation, reopen behavior, lifecycle transitions, assignment, comments, and ordered history. Added JPA entities, repositories/adapters, transaction wrapper, DTOs, filtered APIs, and Flyway V3 schema.
- Rebalanced device health into six explained factors totaling 100 points: connectivity 30, telemetry 20, sensor status 15, battery 10, active anomalies 15, critical incidents 10.
- Replaced the Incidents placeholder with incident/anomaly views, filters, details, lifecycle controls, assignment, comments, timeline, and detection-rule settings. Added typed frontend API functions, React Query hooks, and API contract tests. Replaced the native filter selects with a keyboard-accessible dark listbox dropdown to avoid the browser's mismatched blue option menu.
- Corrected the `/api/v1/telemetry` 500 root cause found during local startup: Spring could not infer unnamed request parameter names without compiler parameter metadata. Controller path/query annotations now specify explicit names; unexpected server errors are logged with stack traces while API responses remain generic.
- Updated the Phase 5 status/version endpoint, README, roadmap, data model, project guide, and this phase record.

**Verified:**
- `mvn -pl sentinel-core test` — **118 tests passed**.
- `mvn -pl sentinel-backend -am -DskipTests compile` — success against real Spring/JPA dependencies.
- `mvn -f sentinel-backend\pom.xml -Dtest=StatusControllerTest test` — **1 test passed** after updating the stale Phase 1 status assertion.
- Started a Phase 5 Spring instance on port 8081 against an isolated PostgreSQL database. Flyway applied V1–V3 and Hibernate schema validation passed; health, anomaly rules, and incident APIs returned successfully.
- End-to-end HTTP exercise created a device and sensor, ran a threshold-crossing simulation, retrieved persisted anomaly-linked incidents and telemetry references, performed acknowledge → investigate → assign → comment → resolve → reopen, and queried the updated device health score. The temporary server and isolated database were stopped and removed.
- Frontend `npm test -- --run` — **32 tests passed**; `npm run build` — TypeScript check and production build succeeded.
- The full backend test run under Java 25 is blocked by 14 Mockito/Byte Buddy mock-initialization errors (the pinned Byte Buddy supports Java through 23). The stale status assertion was fixed and its focused test passes; run the full backend suite under Java 21.

---

## Phase 6 — Concurrency, Performance and Device Operations

**Implemented:**
- Added a bounded `ArrayBlockingQueue` telemetry ingestion engine with four fixed consumer threads, explicit queue saturation backpressure, bounded latency samples, worker counters, P95/P99 calculation, and `@PreDestroy` shutdown.
- Routed `SimulationRunner` telemetry ticks through the queue and the existing `TelemetryProcessingService`.
- Added startup reconciliation that reschedules persisted `RUNNING` simulations after `ApplicationReadyEvent`.
- Added framework-independent `DeviceCommand` domain types, lifecycle transitions, repository port, and management service.
- Added Flyway V4 command persistence and JPA mapper/adapter/repository integration.
- Added asynchronous command execution for status, reporting interval, restart, sensor enable/disable, diagnostics, and scenario changes. Command execution is five-second timed and isolated in a managed four-thread pool.
- Added command submission/history/detail REST endpoints and processing-metrics endpoint.
- Replaced the Commands placeholder with real command controls and history, and added live queue/latency metrics to Commands and Simulator.
- Updated status to version `0.6.0` and Phase 6.

**Verified:**
- `mvn -pl sentinel-core test` — **121 tests passed** after correcting the one assertion issue found in the new command unit test.
- Backend `mvn -pl sentinel-backend -am -DskipTests compile` succeeds with real Spring/JPA dependencies.
- Frontend `npm test -- --run` — **32 tests passed**; `npm run build` — TypeScript check and production build succeeded.
