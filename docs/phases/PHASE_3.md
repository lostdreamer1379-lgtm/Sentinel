# Phase 3 — Telemetry Engine and Virtual Device Simulator

## Objective

Build the core IoT functionality: a user can create a new device, configure its sensors, start its simulation, and see actual telemetry stored in PostgreSQL, with every generated event passing through the shared telemetry processing pipeline.

## Features implemented

- `TelemetryEvent` domain entity and the shared `TelemetryProcessingService` pipeline — the one path both simulated and (eventually) real device telemetry must go through.
- `Simulation` domain entity with an explicit CREATED/RUNNING/PAUSED/STOPPED/FAILED state machine.
- 8 built-in simulation scenarios implementing the Strategy Pattern, selected via the Factory Pattern (`ScenarioFactory`).
- `SimulationManagementService` — framework-free orchestration, following `DeviceManagementService`'s established shape.
- `SimulationRunner` — the `ScheduledExecutorService`-based concurrency engine actually driving recurring telemetry generation for every running simulation.
- Full REST APIs for simulation lifecycle (`/api/v1/simulations/...`) and telemetry queries (`/api/v1/telemetry`, `/api/v1/devices/{id}/telemetry`, `/api/v1/sensors/{id}/telemetry`).
- Frontend: a real Simulator page (device/scenario/interval selection, live lifecycle controls, live generated/processed/failed counters) and a real Telemetry page (device-filtered, paginated event table).

## Files created or modified

**`sentinel-core`:** `telemetry/{TelemetryEventId,TelemetrySource,TelemetryEvent,TelemetryQuery,TelemetryPage,TelemetryRepository,TelemetryProcessingResult,TelemetryProcessingService}.java` (+ tests); `simulation/{SimulationId,SimulationStatus,ScenarioType,SimulationScenario,NormalOperationScenario,TemperatureSpikeScenario,BatteryDrainScenario,DeviceDisconnectionScenario,VoltageInstabilityScenario,SensorMalfunctionScenario,HighFrequencyTelemetryScenario,RecoveryScenario,ScenarioFactory,Simulation,SimulationRepository,CreateSimulationCommand,SimulationManagementService}.java` (+ tests).

**`sentinel-backend`:** `telemetry/{TelemetryEventEntity,TelemetrySourceJpa,SpringDataTelemetryRepository,TelemetryEventMapper,JpaTelemetryRepositoryAdapter,TelemetryQueryService,TelemetryEventResponse,TelemetryPageResponse,TelemetryController}.java`; `simulation/{SimulationEntity,SimulationStatusJpa,ScenarioTypeJpa,SpringDataSimulationRepository,SimulationMapper,JpaSimulationRepositoryAdapter,SimulationBeanConfig,SimulationRunner,TransactionalSimulationService,CreateSimulationRequest,ScenarioChangeRequest,SimulationResponse,SimulationController}.java` (+ `SimulationControllerTest`); `db/migration/V2__simulations_and_telemetry.sql`.

**`sentinel-frontend`:** `src/lib/{simulations,telemetry}.ts`, `src/hooks/{useSimulations,useTelemetry}.ts`, `src/components/simulator/{SimulationStatusBadge,CreateSimulationForm,SimulationCard,scenario-meta}.{ts,tsx}` (+ tests), `src/pages/{SimulatorPage,TelemetryPage}.tsx` (both rewritten), `src/types/device.ts` (extended with Simulation types), `src/pages/DashboardPage.tsx` (stale copy fix).

## Important Java classes

- **`TelemetryProcessingService`** (`sentinel-core`) — the shared pipeline. Every processing stage from the product brief's Section 5.3 numbered list (verify device, verify sensor, validate reading, detect duplicates, detect out-of-order) is implemented here, in order, as one method both the simulator and any future real-device path call identically.
- **`Simulation`** (`sentinel-core`) — owns the lifecycle state machine and running counters, explicitly without any knowledge of threads or scheduling; see its Javadoc for the full domain/infrastructure split rationale.
- **`ScenarioFactory`** + the 8 `SimulationScenario` implementations (`sentinel-core`) — Strategy + Factory Patterns, each scenario documented with the specific reason its generation algorithm is a genuinely distinct strategy rather than a parameterized variant of another.
- **`SimulationRunner`** (`sentinel-backend`) — the concurrency engine. By far the most detailed Javadoc in the codebase so far, walking through every concurrency utility used (`ScheduledExecutorService`, `ConcurrentHashMap`, `AtomicLong`) and why, plus the failure-isolation and graceful-shutdown design.

## Java concepts demonstrated

- **Sealed interfaces with pattern matching** (`TelemetryProcessingResult`, consumed via exhaustive `switch` expressions in `SimulationRunner.recordOutcome`) — modeling several expected, non-exceptional outcomes as a closed type hierarchy the compiler can check for exhaustiveness.
- **`ScheduledExecutorService`** (`scheduleAtFixedRate`) as the Section 2.3 concurrency requirement explicitly calls for — one bounded, shared pool rather than per-simulation threads.
- **`ConcurrentHashMap`** for safe concurrent start/stop of simulations from different HTTP request threads, and **`AtomicLong`** for each simulation's tick counter.
- **Named daemon thread factory** (`Executors.newScheduledThreadPool(POOL_SIZE, customFactory)`) for legible thread dumps — a small but genuine production-debugging consideration.
- **Graceful shutdown** via `@PreDestroy` + bounded `awaitTermination` + `shutdownNow()` fallback — the standard `ExecutorService` shutdown idiom, applied for a real reason (ticks mid-persist should finish, not be interrupted).
- **Failure isolation**: catching `Throwable` (not just `Exception`) at the tick boundary and marking only the one simulation `FAILED`, so a single bug in one scenario's math can never cancel the shared executor or crash the application.
- **`java.util.random.RandomGenerator`** with algorithm selection (`RandomGenerator.of("L64X128MixRandom")` in tests) and seeded `java.util.Random` for deterministic simulation reproducibility.
- **Strategy Pattern** (`SimulationScenario` + 8 implementations) and **Factory Pattern** (`ScenarioFactory`) — both explicitly required by the product brief and both justified in this codebase by a concrete reason (see `ScenarioFactory`'s Javadoc) rather than applied for their own sake.

## Architecture decisions

- **The telemetry pipeline lives entirely in `sentinel-core`, calls into `DeviceRepository`/`TelemetryRepository` ports only.** `TelemetryProcessingService` has zero Spring/JPA dependency, exactly like `DeviceManagementService`.
- **`Simulation`'s state machine and `SimulationRunner`'s scheduling are deliberately separate classes in separate modules.** See `Simulation`'s Javadoc for the full rationale — this is the same domain/infrastructure split as `Device`/`DeviceManagementService`/`TransactionalDeviceManagementService`, extended to cover actual threading infrastructure for the first time in this project.
- **`telemetry_events` has no foreign keys to `devices`/`sensors`**, unlike `simulations.device_id` which cascades on device deletion. Telemetry history should survive a device being archived or (in principle) removed — see the migration's inline comment.
- **High-frequency telemetry is a property of the simulation's configured interval, not a separate value-generation algorithm** — `HighFrequencyTelemetryScenario` delegates to `NormalOperationScenario` rather than duplicating its logic; see that class's Javadoc.

## API changes

Added the full simulation and telemetry query contracts (see README.md section 13 for the complete list).

## Database changes

Added `V2__simulations_and_telemetry.sql`: `simulations` (FK to `devices`, cascades on delete) and `telemetry_events` (no FKs, by design) tables, with indexes matching both new JPA entities' `@Index`/query-method needs.

## Frontend changes

`SimulatorPage` rewritten: device/scenario/interval selection (with optional deterministic seed), live simulation cards with lifecycle controls and live-polling counters. `TelemetryPage` rewritten: device-filtered, paginated telemetry event table, also live-polling. `DashboardPage` and the backend's `StatusController` had stale "Phase 3 is future work" copy corrected now that this phase is complete.

## Tests written

- `sentinel-core`: `TelemetryEventTest` (8), `TelemetryProcessingServiceTest` (9), `SimulationTest` (16), `ScenarioTest` (9), `SimulationManagementServiceTest` (6) — 48 new JUnit scenarios.
- `sentinel-backend`: `SimulationControllerTest` (4 scenarios, MockMvc + Mockito).
- `sentinel-frontend`: `SimulationStatusBadge.test.tsx` (5), `scenario-meta.test.ts` (4) — 9 new Vitest scenarios.

## Tests actually executed

- **`sentinel-core`:** Maven Central re-confirmed unreachable before starting this phase. `javac --release 21` compiled all sources cleanly. Extended the standalone harness with `TelemetryVerificationHarness` (17 scenarios) and `SimulationVerificationHarness` (30 scenarios), both executed with plain `java`. **Results: 17/17 and 30/30 passed, both on the first run.** Combined with Phase 1/2's device harness (still 35/35, re-confirmed with no regression): **82/82 total scenarios passing** across all three harnesses.
- **`sentinel-backend`:** Still not runnable via `mvn test`/`mvn verify`. Extended Phase 2's stub-annotation approach with roughly a dozen more stub types (`@Index`, `@Min`, SLF4J, `@PreDestroy`, Spring Data `Page`/`Pageable`, `@RequestParam`, `@Configuration`/`@Bean`) and compiled `sentinel-core` + all stubs + the real `device`, `telemetry`, and `simulation` packages together. **Result: zero compilation errors, 145 class files**, including `SimulationRunner` — by far the most concurrency-heavy and structurally complex class in the project. This remains type-correctness verification only; see the Known Issues section below and `docs/IMPLEMENTATION_LOG.md` for the full, repeated caveat about what this does and doesn't prove. `SimulationControllerTest` was not executed. Additionally, both new JPA entities' column mappings were cross-checked by hand against the Flyway migration's column names (a mismatch here would only otherwise surface at application startup against a real database, since Hibernate's `ddl-auto` stays `validate`).
- **`sentinel-frontend`:** Fully executed. `npx tsc -b` — zero errors. `npx vitest run` — **28/28 tests passed**. `npx vite build` — production build succeeded.

## How to run the new features

See README.md sections 9–12. Once running: register a device with at least one sensor (Phase 2's Devices page), go to Simulator, create a simulation choosing that device and a scenario, click Start, and watch the generated/processed/failed counters update live. View the resulting events on the Telemetry page, filterable by device.

## Known issues

- **`sentinel-backend` has now gone three phases without compiling or running against real Spring/JPA/PostgreSQL.** This is the single most important thing to address before Phase 4. The concurrency engine (`SimulationRunner`) in particular has real runtime risk that type-correctness checking cannot catch: whether `scheduleAtFixedRate` behaves as intended under concurrent start/stop calls, whether `@PreDestroy` actually fires in Spring's shutdown sequence, and whether the whole pipeline performs correctly against a real PostgreSQL instance under load are all genuinely unverified.
- **Simulations do not survive an application restart.** `SimulationRunner`'s scheduled tasks are purely in-memory; a simulation `RUNNING` in the database when the backend restarts will not automatically resume ticking. A startup reconciliation step (using `SimulationRepository.findActive()`) is a reasonable Phase 4 or Phase 6 addition.
- `SimulationControllerTest` is written but not executed, same reason as `DeviceControllerTest` in Phase 2.
- The Telemetry page's per-sensor filtering and aggregated charts are deferred to Phase 4, which needs the same aggregation queries for device health — see `TelemetryPage`'s inline comment.

## Next phase dependencies

Phase 4 (Monitoring, Device Health and Dashboard) depends on:
- `TelemetryEvent`/`TelemetryRepository` (done) — device health's "recent telemetry" input and the dashboard's charts both query through this.
- `DeviceDisconnectionScenario` (done) — the scenario Phase 4's connectivity monitor should be tested against: a simulation running this scenario should cause the device to flip to `OFFLINE` once its heartbeat window is missed.
- `SimulationRunner`'s `ScheduledExecutorService` pattern (done) — Phase 4's connectivity monitor will likely need its own scheduled, recurring check, and should follow the same bounded-pool, failure-isolated design rather than inventing a new pattern.
- `TelemetryQuery`/`TelemetryPage` (done) — Phase 4 extends these with aggregation support (min/max/avg over a time window) rather than replacing them.
