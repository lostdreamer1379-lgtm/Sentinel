# Sentinel — Architecture

## 1. Product vision

Sentinel is an intelligent IoT Device Operations Platform that lets operators register, configure, simulate, monitor and manage virtual IoT devices through a centralized operational dashboard. It receives telemetry, validates and processes readings, detects abnormal conditions, calculates device health, creates incidents, and surfaces operational insight — as one coherent, integrated application rather than a loose collection of CRUD screens.

## 2. The problem

IoT fleets create recurring operational challenges: monitoring many devices at once, detecting disconnections, spotting abnormal readings, processing high telemetry volume, avoiding duplicate alerts for one ongoing issue, managing incidents through a real lifecycle, understanding device health at a glance, retaining history, handling concurrent events correctly, and giving operators information they can actually act on. Sentinel addresses all of these inside a single integrated platform rather than bolting together point solutions.

## 3. Engineering priority: Java

Java is the centerpiece of this project's engineering, not a thin layer between React and PostgreSQL. The product is structured so that real engineering problems — domain modeling, concurrency, state machines, scheduling — are solved in Java, in `sentinel-core` and `sentinel-backend`, and are documented as they are implemented in `docs/JAVA_ENGINEERING_GUIDE.md` (created once Phase 2 delivers enough implementation to document meaningfully).

## 4. Module boundaries

```
sentinel-core      (no Spring, no JPA, no servlet API — pure Java domain logic)
   ↑ depended on by
sentinel-backend    (Spring Boot: REST, Spring Data JPA, Security, Flyway, Actuator)
   ↑ called over HTTP by
sentinel-frontend    (React + TypeScript SPA, Vite build)
```

### Why `sentinel-core` has zero framework dependency

This is a deliberate dependency-inversion boundary. `sentinel-core` defines domain entities (`Device`, `Sensor`), value objects (`DeviceId`, `SensorId`), domain exceptions, and **repository port interfaces** (`DeviceRepository`) that describe what persistence operations the domain needs without saying how they're implemented. `sentinel-backend` provides the "how" — a Spring Data JPA adapter implementing `DeviceRepository` (arriving in Phase 2).

Concretely, this buys three things:

1. **Fast, framework-free unit tests.** `DeviceTest` and `SensorTest` run in milliseconds with no Spring context to bootstrap — see `sentinel-core/src/test/java`.
2. **Enforced encapsulation of domain rules.** Nothing outside `Device`/`Sensor` can construct an aggregate that violates a domain invariant (blank name, inverted range, equal thresholds), because validation lives inside the constructor/mutator methods, not in a separate "service" that could be bypassed.
3. **A real demonstration of SOLID's Dependency Inversion Principle**, not just a diagram claiming it: `sentinel-backend`'s application services will depend on `DeviceRepository` (the abstraction in `sentinel-core`), never directly on a JPA repository implementation.

## 5. Why a modular monolith, not microservices

The product brief is explicit about this, and it's the right call for this project's actual scale: one team, one deployable, a bounded telemetry/anomaly/incident domain that doesn't need independent scaling per module. Microservices would add distributed-systems complexity (network calls between services, eventual consistency, service discovery) without a problem that justifies it. The modular monolith gets the *organizational* benefit of microservices — clear module boundaries, each with its own responsibility — without the *operational* cost. Module boundaries inside `sentinel-backend` (device management, simulation, telemetry, anomaly detection, incident management, device operations, analytics, security) are enforced by package structure and code review discipline, not process boundaries; if a module ever needs to scale independently, its boundary is already clean enough to extract.

## 6. Layering inside `sentinel-backend`

- **`config`** — Spring configuration: CORS, security, (later) JPA auditing, async executors.
- **`common`** / **`web`** — cross-cutting concerns: the global exception handler, the uniform `ApiError` response shape, shared DTOs.
- **Per-domain packages** (`device`, `sensor`, and from Phase 3 onward `simulation`, `telemetry`, `anomaly`, `incident`, `command`) — each will contain its own REST controller, application service, and JPA adapter implementing the matching `sentinel-core` repository port.

## 7. Persistence strategy

PostgreSQL is the real datastore from Phase 1 onward — not an in-memory substitute. Flyway owns schema migrations (`sentinel-backend/src/main/resources/db/migration/`); Hibernate's `ddl-auto` is set to `validate`, never `update` or `create`, so the schema is never silently auto-generated — every schema change is a reviewed, versioned SQL migration. `V1__init_devices_and_sensors.sql` creates the `devices`, `device_tags`, and `sensors` tables Phase 2's JPA entities will map onto.

## 8. API design

Versioned REST under `/api/v1/`. The implemented API covers status, authentication/users, devices/sensors, simulations, telemetry, monitoring, incidents, commands, audit events, and analytics. OpenAPI/Swagger UI is not wired; the maintained route summary is in `docs/API_DOCUMENTATION.md`.

## 9. Error handling

Every API error — whether from domain validation (`InvalidDomainStateException`), a missing entity (`EntityNotFoundException`), an illegal state transition (`IllegalStateTransitionException`), or request validation (`MethodArgumentNotValidException`) — is translated by `GlobalExceptionHandler` into one uniform `ApiError` JSON shape with a consistent HTTP status (400/404/409/500). This is the single seam where domain exceptions (which carry zero knowledge of HTTP) become web concerns.

## 10. Security posture (Phase 7)

The API uses stateless HS256 JWTs and BCrypt password hashing. Bootstrap is limited to creating the first administrator. API access is role-based: all signed-in roles can read; administrators and operators can mutate operational data; user management and audit history are administrator-only. Incident actors are derived from the authenticated identity. The signing secret must be supplied via `SENTINEL_JWT_SECRET` and contain at least 32 UTF-8 bytes. These controls are implemented but have not had a production security assessment; see `docs/LOCAL_HANDOFF.md` for runtime-verification blockers.

## 11. Visual design references

Three screenshots were used as design direction for the frontend shell (not copied literally):

1. **A dark IoT fleet dashboard** — informed the dashboard layout, sidebar, online/offline summary cards, and the dark theme with teal accents.
2. **KaaIoT's device management screen** — informed device detail layout: metadata, device statistics, telemetry charting, and command execution/history panels (for Phase 2 onward).
3. **All Quiet's incident detail screen** — informed incident detail layout: severity, status, event history timeline, and action buttons (acknowledge/comment/resolve/reopen), for Phase 5.

The resulting palette (deep charcoal backgrounds, restrained teal/cyan accents, warning/critical/success semantic colors) is codified as Tailwind design tokens in `sentinel-frontend/tailwind.config.js` rather than hardcoded throughout components.

## 12. Frontend data flow

React Query (`@tanstack/react-query`) owns server state — caching, polling, retry — so components do not manage fetch lifecycles by hand. `src/lib/api.ts` is the typed fetch wrapper and attaches the bearer token stored in browser `sessionStorage`. Domain clients in `src/lib/` and React Query hooks in `src/hooks/` keep API concerns outside page components. `AuthContext` restores the current account and clears cached queries on sign-out.

## 13. What Phase 1 deliberately does not include

Per the product brief's explicit Phase 1 scope: no device registration, no simulator, no telemetry processing, no anomaly detection, no incidents, no analytics, no commands, no authentication. Every page for these exists and is routed, each showing an honest empty state rather than fabricated data — see `src/components/layout/PlaceholderPage.tsx`.
