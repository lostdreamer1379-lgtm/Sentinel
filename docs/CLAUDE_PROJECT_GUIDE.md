# Sentinel — Project Guide (for resuming work in a new conversation)

If you are picking this project back up in a fresh conversation, read this file first, then `docs/ROADMAP.md`, then `docs/IMPLEMENTATION_LOG.md`'s most recent entries. Upload (or point Claude to) the full project archive so it can inspect actual file contents rather than relying on this guide's summary.

## What this project is

Sentinel: a Java-centric IoT device operations platform, built in 8 phases per the original product brief. Full phase-by-phase requirements live in the brief itself (not reproduced here); this project's `docs/` tracks what has actually been *implemented* against that brief, which is the thing that matters when resuming.

## Current state (update this section at the end of every phase)

- **Completed through:** Phase 5 (Anomaly Detection and Incident Management).
- **In progress:** nothing — Phase 5 complete, awaiting approval to start Phase 6.
- **First thing to do when resuming:** run the backend suite with Java 21 and `mvn -pl sentinel-backend -am verify`. Core tests pass; the backend currently compiles with real Spring/JPA dependencies but Mockito cannot run under the available Java 25 runtime because its pinned Byte Buddy only supports Java 23. See the Phase 5 entry in `docs/IMPLEMENTATION_LOG.md` for exact verification results and remaining runtime checks.
- **Also missing:** the Maven Wrapper (`mvnw`/`mvnw.cmd`) is not committed yet — generate it with `mvn -N io.takari:maven:wrapper -Dmaven=3.9.9`.
- **Also note:** simulations do not survive a backend restart (unchanged from Phase 3). `DeviceHealthCalculator` sums to 100 using six documented factors; keep its Javadoc and `docs/DATA_MODEL.md` synchronized with future changes.

## Ground rules for every future session (carried from the original brief)

1. Generate real, complete source files — never placeholders like "implement the rest here."
2. Maintain the canonical directory structure in this archive. Don't rename packages/modules between sessions.
3. Never replace real backend logic with frontend mock data, and never fill an unfinished page with fake operational data — use explicit empty states (see `src/components/ui/EmptyState.tsx` and `src/components/layout/PlaceholderPage.tsx` for the existing pattern).
4. Never claim a test passed without actually executing it. If the environment can't run a test (e.g. no Maven Central access), say so explicitly in `docs/IMPLEMENTATION_LOG.md`, the way Phase 1 did — don't silently skip the caveat.
5. Update `docs/IMPLEMENTATION_LOG.md` at the end of every batch, and `docs/ROADMAP.md` + this file at the end of every phase.
6. Do not begin a new phase until the previous phase's completion criteria (stated in the original brief) are met.
7. Windows PowerShell compatibility for every command in README.md.

## Key architectural decisions already made (don't relitigate without reason)

- **Modular monolith**, not microservices. See `docs/ARCHITECTURE.md` §5.
- **`sentinel-core` has zero Spring/JPA dependency.** Domain logic lives there; `sentinel-backend` adapts it to the web/persistence world. See `docs/ARCHITECTURE.md` §4.
- **Repository Pattern as explicit ports**: `sentinel-core` defines `DeviceRepository` as an interface; `sentinel-backend` implements it with Spring Data JPA via `JpaDeviceRepositoryAdapter` (Phase 2). Don't let application services depend on JPA repositories directly.
- **Application services live in `sentinel-core`, framework-free.** Domain services depend only on repository port interfaces. Spring-specific concerns (transactions) are applied by thin wrappers in `sentinel-backend` that delegate to them. Preserve this pattern in future domains.
- **JPA entities are never the domain model.** `DeviceEntity`/`SensorEntity`, `TelemetryEventEntity`, `SimulationEntity` (sentinel-backend) are all distinct classes from their sentinel-core domain counterparts, converted via each package's own `*Mapper` using explicit (non-reflective) `switch` expressions. Keep this separation for every future aggregate (`Anomaly`, `Incident`, `DeviceCommand`).
- **Scheduling/concurrency infrastructure lives in sentinel-backend; domain state machines live in sentinel-core.** `Simulation` (sentinel-core) owns the CREATED/RUNNING/PAUSED/STOPPED/FAILED transition rules with zero knowledge of threads; `SimulationRunner` (sentinel-backend) owns the actual `ScheduledExecutorService`/`ConcurrentHashMap`/`AtomicLong` machinery and consults `Simulation`'s persisted state before each tick. Keep this split for Phase 6's device command execution.
- **The telemetry pipeline (`TelemetryProcessingService`) is never bypassed.** Both the simulator and any future real-device ingestion call the exact same `process(...)` method. If a future change ever needs to special-case simulated vs. real telemetry inside the pipeline itself, that's a sign something has gone wrong.
- **Not every scheduled task should use `SimulationRunner`'s hand-rolled `ScheduledExecutorService` pattern.** `ConnectivityMonitorScheduler` uses Spring's `@Scheduled` instead, deliberately — see its Javadoc for when each is the right tool (one fixed recurring task → `@Scheduled`; many dynamic, independently start/stop-able tasks → a hand-rolled executor like `SimulationRunner`).
- **`DeviceHealthCalculator`'s formula is documented and complete through Phase 5.** It totals 100 points across connectivity, telemetry freshness, sensor status, battery, active anomalies, and critical incidents. Keep its Javadoc and `docs/DATA_MODEL.md` synchronized with any future weight changes.
- **A hardcoded placeholder caught during Phase 4 is worth remembering:** an early draft of `HealthController`'s fleet summary endpoint hardcoded online/offline/pending counts to 0 with a comment explaining why deriving them from `DeviceHealth` would be fragile — but never actually fixed it. Caught before compiling, fixed by adding `DeviceMonitoringService.getFleetStatusCounts()`. The lesson generalizes: a comment describing a problem is not a fix for the problem; if a review surfaces a "this is wrong, here's why" comment, finish the job in the same pass.
- **Flyway owns the schema**; Hibernate `ddl-auto` is `validate`, never `update`/`create`.
- **One uniform `ApiError` response shape** for all error types, via `GlobalExceptionHandler`. Keep using it for new exception types rather than inventing a new error shape.
- **Design tokens in `tailwind.config.js`**, not hardcoded hex values in components.
- **React Query owns server state** on the frontend; don't introduce a second state-management library for the same concern.

## Where things live

| What | Where |
|---|---|
| Domain entities + application services | `sentinel-core/src/main/java/com/sentinel/core/{device,sensor,telemetry,simulation}/` |
| Domain exceptions | `sentinel-core/src/main/java/com/sentinel/core/exception/` |
| Spring config | `sentinel-backend/src/main/java/com/sentinel/backend/config/` |
| Status endpoint | `sentinel-backend/src/main/java/com/sentinel/backend/common/` |
| Device/sensor JPA entities, mapper, adapter, controller | `sentinel-backend/src/main/java/com/sentinel/backend/device/` |
| Telemetry JPA entity, mapper, adapter, query service, controller | `sentinel-backend/src/main/java/com/sentinel/backend/telemetry/` |
| Simulation JPA entity, mapper, adapter, **`SimulationRunner` (concurrency engine)**, controller | `sentinel-backend/src/main/java/com/sentinel/backend/simulation/` |
| Health: `ConnectivityMonitorScheduler` (`@Scheduled`), bean config, controller | `sentinel-backend/src/main/java/com/sentinel/backend/health/` |
| Anomaly/incident core services, JPA adapters, APIs, scheduler | `sentinel-core/src/main/java/com/sentinel/core/{anomaly,incident}/` and `sentinel-backend/src/main/java/com/sentinel/backend/{anomaly,incident}/` |
| DB migrations | `sentinel-backend/src/main/resources/db/migration/` |
| Frontend pages and incident data hooks | `sentinel-frontend/src/pages/`, `src/hooks/useIncidents.ts`, `src/lib/incidents.ts` |
| Frontend layout | `sentinel-frontend/src/components/layout/` |
| Frontend API client | `sentinel-frontend/src/lib/` |

## How to hand this back to Claude in a new conversation

Upload the project archive (or the relevant subset) and say something like: *"Continue the Sentinel project. Read docs/CLAUDE_PROJECT_GUIDE.md, docs/ROADMAP.md and the latest entries in docs/IMPLEMENTATION_LOG.md, then begin Phase 6 after confirming the Phase 5 verification caveats."*
