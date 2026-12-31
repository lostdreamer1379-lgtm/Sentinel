# Phase 2 — Java Core and Device Management

## Objective

Establish the full device management domain and deliver functional, end-to-end device registration and management: a user can register a completely new device with multiple sensors, persist it to PostgreSQL, retrieve it, and modify it through the interface, with no source code change required to register a new kind of device.

## Features implemented

- `DeviceManagementService` — framework-free application service in `sentinel-core` orchestrating device registration, sensor configuration, and lifecycle operations, enforcing cross-aggregate invariants (name uniqueness) that no single `Device` can check about itself.
- JPA persistence layer in `sentinel-backend`: `DeviceEntity`/`SensorEntity`, `DeviceMapper`, `JpaDeviceRepositoryAdapter` implementing the `DeviceRepository` port.
- `TransactionalDeviceManagementService` — Spring `@Service` wrapper applying `@Transactional` boundaries around the framework-free service.
- Full REST API for devices and sensors: list, register, get, update, rename, archive, enable, disable, list sensors, add sensor, remove sensor.
- Frontend device management: listing with search/filter/sort/pagination, multi-sensor registration form, lifecycle actions (enable/disable/archive) with confirmation.

## Files created or modified

**`sentinel-core`:** `RegisterDeviceCommand.java`, `RegisterSensorCommand.java`, `DeviceManagementService.java`, `InMemoryDeviceRepository.java` (test), `DeviceManagementServiceTest.java`.

**`sentinel-backend`:** `DeviceEntity.java`, `SensorEntity.java`, `DeviceStatusJpa.java`, `DeviceTypeJpa.java`, `MetricTypeJpa.java`, `SensorDataTypeJpa.java`, `DeviceMapper.java`, `SpringDataDeviceRepository.java`, `JpaDeviceRepositoryAdapter.java`, `TransactionalDeviceManagementService.java`, `DeviceRegistrationRequest.java`, `DeviceUpdateRequest.java`, `DeviceRenameRequest.java`, `SensorRegistrationRequest.java`, `DeviceResponse.java`, `SensorResponse.java`, `DeviceController.java`, `DeviceControllerTest.java` (test).

**`sentinel-frontend`:** `src/lib/devices.ts`, `src/hooks/useDevices.ts`, `src/components/devices/{DeviceStatusBadge,SensorDraftRow,DeviceRegistrationForm,DeviceTable}.tsx` (+ test files), `src/components/devices/sensor-draft.ts` (+ test), `src/components/ui/{FormField,Modal,Button}.tsx`, `src/pages/DevicesPage.tsx` (rewritten), `src/types/device.ts` (extended).

## Important Java classes

- **`DeviceManagementService`** (`sentinel-core`) — depends only on the `DeviceRepository` port, never on a concrete JPA repository. Every method follows load → domain method call → save; the service's own responsibility is strictly orchestration (uniqueness checks, not-found translation), while single-aggregate invariants stay inside `Device`/`Sensor`.
- **`DeviceMapper`** (`sentinel-backend`) — bidirectional domain ⇄ JPA entity conversion using explicit `switch` expressions (not `Enum.valueOf(name())` reflection-by-name-matching), so a renamed constant on either side of the domain/persistence boundary fails to compile rather than failing silently at runtime.
- **`JpaDeviceRepositoryAdapter`** (`sentinel-backend`) — the concrete implementation of the Repository Pattern / Adapter Pattern: implements sentinel-core's `DeviceRepository` interface on top of Spring Data JPA, so `DeviceManagementService` (and its tests) never need to know JPA exists.
- **`TransactionalDeviceManagementService`** (`sentinel-backend`) — the seam where "is this operation transactional" (an infrastructure concern) is decided, kept entirely out of the framework-free service it wraps.

## Java concepts demonstrated

- Dependency Inversion Principle made concrete: `DeviceManagementService` depends on an abstraction (`DeviceRepository`) that `sentinel-backend` implements, not the reverse.
- Command objects (`RegisterDeviceCommand`, `RegisterSensorCommand`) as records, distinct from web-layer request DTOs, demonstrating the difference between request-shape validation (Jakarta Bean Validation, at the boundary) and domain validation (inside the aggregate itself).
- Adapter Pattern (`JpaDeviceRepositoryAdapter`) translating between a port interface and a concrete persistence technology.
- Explicit `switch` expressions for enum translation instead of reflective name-matching, trading a small amount of boilerplate for compile-time safety across a module boundary.
- `Optional` chaining (`jpaRepository.findById(...).map(mapper::toDomain)`) for repository lookups.
- Separation of transaction management (Spring, `sentinel-backend`) from business orchestration (framework-free, `sentinel-core`) — two different concerns kept in two different classes rather than one class doing both.

## Architecture decisions

- **Application services live in `sentinel-core`, not `sentinel-backend`.** This was not explicitly mandated by the product brief's suggested package structure, but follows directly from the brief's own "core module must not depend on Spring Boot, JPA or web frameworks" rule (Section 7) combined with wanting application-level orchestration logic (not just entities) to be unit-testable without a Spring context. The cost is the `TransactionalDeviceManagementService` wrapper; the benefit is `DeviceManagementServiceTest`'s 12 scenarios running in milliseconds against a hand-rolled fake with zero mocking framework.
- **JPA entities are a separate class hierarchy from domain entities.** Discussed in full in `DeviceEntity`'s Javadoc and `docs/CLAUDE_PROJECT_GUIDE.md`.
- **Archive, not delete, is the destructive device action exposed over HTTP.** `DELETE /api/v1/devices/{id}` calls `archiveDevice`, not a hard delete — see the Javadoc on `DeviceController.archiveDevice` for the rationale (preserving historical telemetry/incident records once Phase 3/5 add them).

## API changes

Added the full device/sensor contract:
```
GET    /api/v1/devices
POST   /api/v1/devices
GET    /api/v1/devices/{id}
PUT    /api/v1/devices/{id}
PATCH  /api/v1/devices/{id}/name
DELETE /api/v1/devices/{id}          (archives, not hard-deletes)
POST   /api/v1/devices/{id}/enable
POST   /api/v1/devices/{id}/disable
GET    /api/v1/devices/{id}/sensors
POST   /api/v1/devices/{id}/sensors
DELETE /api/v1/devices/{id}/sensors/{sensorId}
```

## Database changes

None — Phase 2's JPA entities map onto the schema already migrated in Phase 1 (`V1__init_devices_and_sensors.sql`). No new migration was needed.

## Frontend changes

`DevicesPage` fully rewritten: real device listing (search, status filter, sortable columns, pagination), a registration modal supporting multi-sensor configuration in one flow, and row-level lifecycle actions (enable/disable/archive) with a confirmation prompt before archiving.

## Tests written

- `sentinel-core`: `DeviceManagementServiceTest` — 12 scenarios.
- `sentinel-backend`: `DeviceControllerTest` — 6 scenarios (MockMvc standalone + Mockito).
- `sentinel-frontend`: `DeviceStatusBadge.test.tsx` (5 scenarios), `sensor-draft.test.ts` (7 scenarios).

## Tests actually executed

- **`sentinel-core`:** Maven Central remained unreachable (re-confirmed, not assumed). `javac --release 21` compiled all 16 main source files cleanly. The Phase 1 standalone harness was extended with all 12 new `DeviceManagementService` scenarios and executed with plain `java`: **35/35 total scenarios passed** (23 from Phase 1 + 12 new), first run, no bugs found this time.
- **`sentinel-backend`:** Still not runnable via `mvn test`/`mvn verify` (same constraint). Took the verification a step further than Phase 1: wrote ~250 lines of minimal local stub annotations for `jakarta.persistence`, `jakarta.validation.constraints`, Spring stereotypes, `JpaRepository`, `@Transactional`, and the Spring MVC annotations/types this phase's code uses, then compiled the real `sentinel-core` + these stubs + the real `sentinel-backend/device` package together with `javac`. **Result: zero compilation errors.** This confirms type-correctness (right method names, right types, right generics, exhaustive switches) but explicitly does **not** confirm runtime behavior — Hibernate mapping correctness, transaction semantics, Spring bean wiring, and JSON serialization are all unverified. `DeviceControllerTest` itself was not executed.
- **`sentinel-frontend`:** Fully executed. `npx tsc -b` — zero errors. `npx vitest run` — **19/19 tests passed** (12 new + 7 carried over). `npx vite build` — production build succeeded.

## How to run the new features

See README.md sections 9–12. Once the backend and frontend are both running: open `http://localhost:5173/devices`, click "Register Device," fill in a name and device type, optionally add sensors, and submit. The device appears in the table immediately (React Query cache invalidation on mutation success).

## Known issues

- `sentinel-backend` remains unverified at the `mvn verify` level across two phases now — the single highest-priority action before Phase 3 adds more backend code.
- The device registration form makes N+1 sequential API calls (1 device + N sensors) rather than a single combined endpoint; if a sensor attach fails after the device was created, the form surfaces this explicitly rather than claiming total failure or silently losing the device. A combined "register device with sensors" endpoint is a reasonable Phase 3+ refinement if this proves annoying in practice, but splitting the calls keeps the REST contract from Phase 1's design intact for now.
- Maven Wrapper still not committed (unchanged from Phase 1 — still blocked on Maven Central access).

## Next phase dependencies

Phase 3 (Telemetry Engine and Virtual Device Simulator) depends on:
- `Device`/`Sensor` domain model and `DeviceRepository` (done) — Phase 3's `TelemetryEvent` processing will look up devices/sensors through the same repository.
- `DeviceManagementService`'s pattern of framework-free application services in `sentinel-core` (done) — Phase 3's `SimulationService`/`TelemetryService` should follow the same shape.
- The `/api/v1/devices/{id}/sensors` endpoint (done) — the Simulator page's device/sensor selection UI will call it directly.
- `DeviceTable`'s UI patterns (search/filter/sort/pagination, lifecycle action menu) — reusable for the Simulator and Telemetry pages' own listings.
