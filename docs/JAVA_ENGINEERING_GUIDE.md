# Java Engineering Guide

## Module boundaries

`sentinel-core` contains framework-independent domain objects, value types, state transitions, and repository ports. `sentinel-backend` adapts those ports to Spring MVC, Spring Data JPA, PostgreSQL, scheduling, and security. Keep framework annotations and persistence details out of core.

## Domain and application services

Aggregates such as `Device`, `Simulation`, and `DeviceCommand` own their invariants and lifecycle rules. Framework-free services coordinate cross-aggregate use cases through interfaces. Backend transactional services define transaction boundaries and coordinate persistence with infrastructure such as the simulation runner.

## Concurrency

Telemetry ingestion is bounded by an `ArrayBlockingQueue` and managed consumers. Simulation and command work use managed executors; avoid unbounded per-request or per-device threads. Shutdown is explicit, and counters/latency samples expose processing pressure.

## Persistence

Flyway owns schema changes; Hibernate runs with `ddl-auto: validate`. Backend entities and mappers translate between relational state and core domain objects. Add a migration for every schema change and validate it against PostgreSQL before release.

## Tests

Use focused core unit tests for domain invariants, backend tests for HTTP/security/persistence boundaries, and frontend tests for user-visible behavior. Run `mvn -pl sentinel-core test`, backend tests on Java 21, and the frontend commands in `TESTING_GUIDE.md`.
