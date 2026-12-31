# Phase 1 — Foundation and Product Shell

## Objective

Establish the project architecture and initial visual identity: a Maven multi-module backend foundation, a working domain model core, a complete React/TypeScript/Vite/Tailwind frontend shell matching the three supplied design references, and the documentation set the rest of the project builds on.

## Features implemented

- Maven multi-module backend (`sentinel-core`, `sentinel-backend`) with a clean domain/framework boundary.
- A real, validated domain model: `Device` (aggregate root) and `Sensor`, with lifecycle state machines and threshold-based reading evaluation.
- Spring Boot 3 application shell: config profiles, PostgreSQL + Flyway, global exception handling, CORS, baseline security, one live REST endpoint.
- First Flyway migration (devices/sensors schema).
- Complete, routed, 8-page frontend shell with a persistent sidebar, header with live connectivity status, and design tokens matching the brief's palette.
- Honest empty states everywhere real data doesn't exist yet — no fabricated dashboard numbers.

## Files created or modified

**`sentinel-core`:** `pom.xml`, `DeviceId.java`, `SensorId.java`, `DeviceStatus.java`, `DeviceType.java`, `MetricType.java`, `SensorDataType.java`, `DomainException.java`, `InvalidDomainStateException.java`, `EntityNotFoundException.java`, `IllegalStateTransitionException.java`, `Sensor.java`, `Device.java`, `DeviceRepository.java`, `SensorTest.java`, `DeviceTest.java`.

**`sentinel-backend`:** `pom.xml`, `SentinelApplication.java`, `application.yml`, `application-local.yml`, `application-test.yml`, `V1__init_devices_and_sensors.sql`, `ApiError.java`, `GlobalExceptionHandler.java`, `CorsProperties.java`, `WebConfig.java`, `SecurityConfig.java`, `PlatformStatusResponse.java`, `StatusController.java`, `StatusControllerTest.java`.

**`sentinel-frontend`:** `package.json`, `vite.config.ts`, `tsconfig*.json`, `tailwind.config.js`, `postcss.config.js`, `index.html`, `src/index.css`, `src/types/{device,status}.ts`, `src/lib/{api,status}.ts`, `src/hooks/usePlatformStatus.ts`, `src/components/layout/{nav-items.ts,Sidebar,Header,AppShell,PlaceholderPage}.tsx`, `src/components/ui/{Card,EmptyState,StatusDot}.tsx` (+ `.test.tsx` for the latter two), `src/pages/*.tsx` (8 pages), `src/App.tsx`, `src/main.tsx`, `src/vite-env.d.ts`, `src/test-setup.ts`.

**Root:** `pom.xml`, `compose.yaml`, `.env.example`, `.gitignore`, `README.md`, `docs/ARCHITECTURE.md`, `docs/DATA_MODEL.md`, `docs/ROADMAP.md`, `docs/IMPLEMENTATION_LOG.md`, `docs/CLAUDE_PROJECT_GUIDE.md`, this file.

## Important Java classes

- **`Device`** (`sentinel-core`) — aggregate root. Owns a `LinkedHashMap<SensorId, Sensor>` (O(1) lookup, preserves registration order), enforces the no-duplicate-enabled-sensor-name invariant, and implements an explicit status state machine (`PENDING → ONLINE ⇄ OFFLINE`, `→ DISABLED → ARCHIVED`, `ARCHIVED` terminal).
- **`Sensor`** (`sentinel-core`) — entity with threshold validation and `evaluate(double)`, which returns an `Optional<ThresholdViolation>` by comparing a reading against configured warning/critical thresholds, direction-aware (handles both "danger is high" metrics like temperature and "danger is low" metrics like battery percentage).
- **`GlobalExceptionHandler`** (`sentinel-backend`) — the one place `sentinel-core`'s framework-free domain exceptions become HTTP responses.

## Java concepts demonstrated

- Encapsulation of domain rules inside entity constructors/mutators (nothing external can construct an invalid `Device`/`Sensor`).
- Records as value objects (`DeviceId`, `SensorId`, `Sensor.ThresholdViolation`, `ApiError`, `PlatformStatusResponse`, `CorsProperties`).
- Enums with behavior (`DeviceStatus.isOperationallyActive()`, `MetricType.defaultUnit()`).
- `Optional` as a return type for "may or may not have a violation" (`Sensor.evaluate`) instead of null or a sentinel value.
- Custom exception hierarchy (`DomainException` → `InvalidDomainStateException` / `EntityNotFoundException` / `IllegalStateTransitionException`).
- `LinkedHashMap` chosen deliberately over `ArrayList`/`HashMap` for `Device`'s sensor collection — see the Javadoc on `Device` for the O(1)-lookup-plus-ordering rationale.
- Dependency inversion via the `DeviceRepository` port interface (implementation arrives in Phase 2).
- Immutable rollback pattern in `Sensor.updateThresholds`/`updateRange` — mutate, validate, roll back on failure, so the entity is never observably left in an invalid state.

## Architecture decisions

See `docs/ARCHITECTURE.md` in full. Highlights: modular monolith (not microservices); `sentinel-core` has zero Spring/JPA dependency; Flyway, not Hibernate `ddl-auto`, owns the schema; one uniform `ApiError` shape for every error type; security is deliberately permissive in Phase 1, documented as temporary.

## API changes

Added: `GET /api/v1/status` → `{ product, version, phase, serverTime }`.

## Database changes

Added `V1__init_devices_and_sensors.sql`: `devices`, `device_tags`, `sensors` tables, with a unique constraint on `devices.name`, foreign keys with `ON DELETE CASCADE` from `sensors`/`device_tags` to `devices`, and indexes on `devices.status` and `sensors.device_id`.

## Frontend changes

Full shell: sidebar (8 nav items, collapsible), header (live backend connectivity indicator polling every 15s via React Query), 8 routed pages, Tailwind design tokens matching the brief's palette, typed API client.

## Tests written

- `sentinel-core`: `SensorTest` (10 scenarios across registration, threshold evaluation, mutation), `DeviceTest` (13 scenarios across registration, sensor management, lifecycle transitions).
- `sentinel-backend`: `StatusControllerTest` (1 scenario, MockMvc standalone).
- `sentinel-frontend`: `EmptyState.test.tsx` (3 scenarios), `StatusDot.test.tsx` (4 scenarios).

## Tests actually executed

**This section is deliberately precise, per the project's testing-honesty rule.**

- **`sentinel-core` domain logic:** the JUnit/AssertJ test *files* are written and included, but `mvn test` itself could not run — this sandbox's network egress allowlist does not include Maven Central (`repo.maven.apache.org`), only `pypi.org`/`npmjs.org`/`crates.io`/GitHub-related domains. Instead: a JDK was installed locally (apt package, not Maven Central), the domain source was compiled directly with `javac --release 21` (succeeded, zero errors), and a dependency-free harness reproducing all 23 test scenarios was written, compiled, and executed with plain `java`. **First run: 22/23 passed.** The one failure caught a real bug — a dead-code branch in `Sensor.validate()` that let equal warning/critical thresholds slip through. Fixed and re-verified: **23/23 passed.** Full detail in `docs/IMPLEMENTATION_LOG.md`.
- **`sentinel-backend`:** **not compiled or tested in this environment** — Spring Boot's dependencies are on Maven Central, which was unreachable. The code was written and reviewed carefully against current Spring Boot 3.3.x / Spring Security 6.x APIs, but this is explicitly flagged as unverified. Running `mvn -pl sentinel-backend -am verify` should be the first action of Phase 2.
- **`sentinel-frontend`:** **fully executed and verified**, because npm registry access was available in this environment. `npm install` succeeded (279 packages). `npx vitest run` → **7/7 tests passed**. `npx tsc -b` → typecheck passed with zero errors (caught and fixed one real gap: missing `@types/node`). `npx vite build` → production build succeeded.

## How to run the new features

See README.md sections 9–12 (Database/Backend/Frontend startup, Test commands).

## Known issues

- Maven Wrapper not yet committed (needs Maven Central access to generate — see `docs/ROADMAP.md`).
- `sentinel-backend` unverified in this build environment (see above) — treat as "written, not yet proven" until `mvn verify` is run.
- `npm audit`: `react-router-dom` bumped to latest 6.x patch (`6.30.6`); a `high` severity advisory range is only fully closed by a v7 major upgrade, intentionally deferred rather than forced.

## Next phase dependencies

Phase 2 (Java Core and Device Management) depends on:
- `Device`/`Sensor` domain model (done) — Phase 2 adds the JPA entities and repository adapter on top.
- `V1__init_devices_and_sensors.sql` schema (done) — Phase 2's JPA entities map directly onto it.
- `DeviceRepository` port interface (done) — Phase 2 implements it.
- `GlobalExceptionHandler` (done) — Phase 2's new domain exceptions (if any) plug into the same handler.
- Frontend `DevicesPage` empty-state shell (done) — Phase 2 replaces its contents with the real registration/listing UI.
