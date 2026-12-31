# Phase 4 — Monitoring, Device Health and Dashboard

## Objective

Transform the application into a useful real-time operations platform: the dashboard reflects actual backend activity and updates when simulations run, with device health computed from a documented (never arbitrary) formula.

## Features implemented

- `DeviceHealthCalculator` — a documented, 4-factor, 100-point scoring formula (connectivity, recent telemetry, sensor status, battery), with every point traceable to a named, explained factor.
- `ConnectivityMonitor` + `ConnectivityMonitorScheduler` — marks devices offline when they miss their heartbeat window, swept every 30 seconds via Spring's `@Scheduled`.
- `TelemetryAggregate` — min/max/avg/count over a time window, the "Aggregations" requirement deferred from Phase 3.
- `DeviceMonitoringService` — framework-free orchestration tying device, telemetry, and health together; also the home of `getFleetStatusCounts()`, added mid-phase to replace an initially-hardcoded placeholder (see Known Issues and the Implementation Log for the full story — this is recorded deliberately, not glossed over).
- REST APIs: `GET /api/v1/devices/{id}/health`, `GET /api/v1/fleet/summary`, `GET /api/v1/sensors/{id}/telemetry/aggregate`.
- Frontend: a real `DashboardPage` (live fleet counts, live average health score, real device status list) and an expandable health-factor breakdown on each device row in `DeviceTable`.

## Files created or modified

**`sentinel-core`:** `health/{DeviceHealth,DeviceHealthCalculator,ConnectivityMonitor,DeviceMonitoringService}.java` (+ tests); `telemetry/TelemetryAggregate.java`, `telemetry/TelemetryRepository.java` (added `aggregate` method) (+ test); `InMemoryTelemetryRepository` updated to implement `aggregate`.

**`sentinel-backend`:** `telemetry/{SpringDataTelemetryRepository,JpaTelemetryRepositoryAdapter,TelemetryQueryService,TelemetryController}.java` (all extended with aggregate support), `telemetry/TelemetryAggregateResponse.java`; `health/{ConnectivityMonitorScheduler,HealthBeanConfig,DeviceHealthResponse,FleetSummaryResponse,HealthController}.java` (+ `HealthControllerTest`).

**`sentinel-frontend`:** `src/lib/health.ts`, `src/hooks/useHealth.ts`, `src/components/devices/DeviceHealthBreakdown.tsx`, `src/pages/DashboardPage.tsx` (rewritten), `src/components/devices/DeviceTable.tsx` (extended with expandable health rows).

## Important Java classes

- **`DeviceHealthCalculator`** (`sentinel-core`) — the single, documented specification of how health is computed. Its Javadoc is the authoritative source; `docs/DATA_MODEL.md` §1.7 restates it for readers who start from the docs rather than the code, but the Javadoc is what to trust if the two ever disagree (and what to update first).
- **`ConnectivityMonitor`** (`sentinel-core`) — framework-free sweep logic, consumed by `ConnectivityMonitorScheduler`'s `@Scheduled` method in sentinel-backend. The same domain/infrastructure split used throughout this project.
- **`DeviceMonitoringService`** (`sentinel-core`) — see Known Issues below for the mid-phase correction made to this class.

## Java concepts demonstrated

- **Linear interpolation** for the telemetry-freshness factor's decay between the fresh and stale windows — a small but genuine numeric technique, not just a step function.
- **Explicit factor validation** (`HealthFactor`'s compact constructor rejecting out-of-range points) as another instance of "encapsulate domain rules in the constructor," the same pattern established by `Device`/`Sensor` in Phase 2.
- **Spring's `@Scheduled`** as a deliberate alternative to Phase 3's hand-rolled `ScheduledExecutorService`, with the choice between them justified by the actual shape of the problem (one fixed task vs. many dynamic ones) rather than picked arbitrarily — see `ConnectivityMonitorScheduler`'s Javadoc.
- **Stream-based aggregation** (`mapToDouble(...).min()/.max()/.average()`) in both the in-memory test fake and the real JPA adapter, kept intentionally identical in approach so the two can't silently drift apart in behavior.

## Architecture decisions

- **Health is computed on demand, never persisted.** No `device_health` table, no Flyway migration this phase. A score is always fresh as of the request; there is no staleness concern to manage for data that is never stored.
- **`DeviceHealthCalculator`'s formula intentionally sums to 100 using only 4 factors right now**, with anomaly/incident inputs an acknowledged Phase 5 gap rather than a placeholder — seen in full in that class's Javadoc.
- **Connectivity status counts are queried directly from `DeviceStatus`, never derived from health factor point values.** This was a design decision reached by *correcting* an initial mistake mid-phase — see Known Issues.
- **`@Scheduled` and `ScheduledExecutorService` coexist in the codebase, each for a reason.** Phase 3's `SimulationRunner` needed dynamic, per-simulation scheduling that `@Scheduled` cannot express; Phase 4's connectivity sweep needed exactly one fixed recurring task, which `@Scheduled` is built for. Picking the heavier tool for the simple problem, or vice versa, would both be mistakes this project tries to avoid.

## API changes

Added: `GET /api/v1/devices/{id}/health`, `GET /api/v1/fleet/summary`, `GET /api/v1/sensors/{id}/telemetry/aggregate?windowMinutes=`.

## Database changes

None. Health is computed, not stored.

## Frontend changes

`DashboardPage` rewritten: online/offline counts and average health score now come from live, polled `GET /api/v1/fleet/summary` data; the device status list shows real devices with real status badges. `DeviceTable` rows are now expandable, revealing `DeviceHealthBreakdown` — every health factor with its point value and explanation, rendered directly from the backend's `DeviceHealthCalculator` output.

## Tests written

- `sentinel-core`: `DeviceHealthCalculatorTest` (13), `ConnectivityMonitorTest` (5), `TelemetryAggregateTest` (3), `DeviceMonitoringServiceTest` (3) — 24 new JUnit scenarios.
- `sentinel-backend`: `HealthControllerTest` (4 scenarios, MockMvc + Mockito).
- `sentinel-frontend`: no new test files this phase — the new UI (dashboard wiring, health breakdown) is thin composition over already-tested primitives (`Card`, `DeviceStatusBadge`, React Query hooks following established patterns), so additional component tests would have mostly re-verified fetch/polling wiring rather than new logic. Judgment call, recorded here rather than left unexplained.

## Tests actually executed

- **`sentinel-core`:** Maven Central re-confirmed unreachable. `javac --release 21` compiled cleanly throughout all four batches. Extended the standalone harness with all 24 new scenarios across health, connectivity, and aggregate concerns. **Results, cumulatively: 13/13 → 18/18 → 20/20 (telemetry) → 21/21 (health).** Combined final total across all four domain harnesses: **35 + 20 + 30 + 21 = 106/106 scenarios passing.**
- **`sentinel-backend`:** Still not runnable via `mvn test`/`mvn verify`. Extended the stub set with `@Scheduled`/`@EnableScheduling` and compiled `sentinel-core` + all stubs + the real `device`, `telemetry`, `simulation`, and new `health` packages together. **Result: zero compilation errors, 163 class files** (up from 145 in Phase 3). This is now four phases of backend code — including a concurrency engine and a scheduled task — that has never executed against real Spring/JPA/PostgreSQL; restated here deliberately rather than let the caveat go stale from repetition. `HealthControllerTest` was not executed.
- **`sentinel-frontend`:** Fully executed. `npx tsc -b` — zero errors. `npx vitest run` — **28/28 tests passed** (no new tests this phase, by the judgment call noted above). `npx vite build` — production build succeeded.

## How to run the new features

See README.md sections 9–12. Once running: the Dashboard page's summary cards and device status list now reflect real registered devices and their live status. Expand a device row on the Devices page to see its full health breakdown. Run a simulation with the `DEVICE_DISCONNECTION` scenario and wait past the 2-minute heartbeat timeout to see the device actually flip to `OFFLINE` on the next 30-second sweep.

## Known issues

- **`sentinel-backend` has now gone four phases without compiling or running against real Spring/JPA/PostgreSQL.** This is stated at the top of the known issues for a reason: it is the single most important thing to address before Phase 5 adds a fifth phase's worth of untested backend code, including a second scheduled task pattern (`@Scheduled`) whose actual runtime behavior remains unverified alongside Phase 3's concurrency engine.
- **A hardcoded-statistics mistake was caught and fixed mid-phase, and is recorded rather than hidden:** an initial draft of `HealthController.getFleetSummary()` returned `0` for online/offline/pending counts, accompanied by a code comment explaining *why* deriving them from `DeviceHealth`'s factor points would be fragile — but the comment described the problem without actually solving it. This was caught during review, before the code was compiled or shipped, by adding `DeviceMonitoringService.getFleetStatusCounts()` to query real `DeviceStatus` values directly. The product brief's Section 15 rule ("never hardcode device statistics") exists precisely to catch this class of mistake, and this incident is kept in the documentation as a concrete example of why that rule matters, not edited out after the fact.
- Charted telemetry trends on the dashboard remain an honest empty state — real aggregate data now exists to build them from (`GET /api/v1/sensors/{id}/telemetry/aggregate`), but the multi-sensor charting UI itself is a planned refinement, not built this phase.
- `HealthControllerTest` is written but not executed, same reason as the controller tests from Phases 2–3.

## Next phase dependencies

Phase 5 (Anomaly Detection and Incident Management) depends on:
- `Sensor.evaluate()` (Phase 2, unused until now) — the per-reading threshold check that Phase 5's anomaly detection will actually consume.
- `ConnectivityMonitor` (done) — "missing heartbeat" detection, one of Phase 5's listed anomaly rules, already exists; Phase 5 wraps it as a formal `Anomaly`.
- `DeviceHealthCalculator`'s documented 4-factor formula (done) — Phase 5 rebalances this, not replaces it, once anomaly/incident data exists.
- `TelemetryAggregate` (done) — spike and sustained-violation detection rules will likely query aggregates rather than raw events.
