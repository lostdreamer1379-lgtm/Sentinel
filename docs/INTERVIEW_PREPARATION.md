# Interview Preparation

## Architecture

Explain the dependency direction: framework-free core defines domain rules and repository ports; the backend implements persistence and HTTP adapters; the SPA consumes versioned REST APIs. The result is a modular monolith, not a microservice system.

## Engineering topics to demonstrate

- Device, simulation, and command lifecycle invariants and explicit state transitions.
- Strategy/Factory scenario generation and shared telemetry validation.
- Bounded queue backpressure, managed consumers, simulation scheduling, and restart reconciliation.
- PostgreSQL/Flyway schema ownership and the JPA/domain mapping boundary.
- JWT authentication, role checks at the API boundary, audit event scope, and why UI hiding alone is insufficient.
- Persisted analytics versus current-state metrics, including why health snapshots and status history exist.

## Be precise about verification

Report the checks actually run: the complete Maven suite passed 121 core and 19 backend tests using `-Dnet.bytebuddy.experimental=true`; 34 frontend tests plus TypeScript/build/lint passed. V5/analytics SQL and full browser/API flows were not exercised against PostgreSQL in this environment. Do not describe the application as production-validated.
