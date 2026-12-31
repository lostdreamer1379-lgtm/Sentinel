# Phase 6 — Concurrency, Performance and Device Operations

**Status: Complete**

Phase 6 adds a real bounded telemetry processing engine and a complete persisted simulated-command workflow.

## Delivered

### Telemetry concurrency

- `TelemetryIngestionEngine` uses an `ArrayBlockingQueue` with capacity 10,000 and four fixed daemon consumer threads.
- `Submission` objects carry the existing telemetry inputs and a `CompletableFuture` result.
- Queue saturation is explicit backpressure: excess submissions are rejected rather than blocking or creating unbounded work.
- Each worker calls the existing `TelemetryProcessingService`; simulator and real-ingestion adapters therefore share the same validation and persistence pipeline.
- Worker outcome counters track submitted, processed, duplicate, rejected, and backpressure-rejected events.
- A bounded latency sample tracks average, P95, and P99 latency. The live snapshot includes queue depth and capacity.
- `@PreDestroy` shuts down the engine and command executors before application termination.

### Simulation resilience

- `SimulationRunner` reconciles persisted `RUNNING` simulations through `ApplicationReadyEvent` after a backend restart.
- It does not resurrect `PAUSED`, `STOPPED`, or `FAILED` simulations.
- Dynamic scheduling continues to use the shared bounded simulation executor and `ConcurrentHashMap` task registry.

### Simulated device commands

- `DeviceCommand` is a framework-independent core aggregate with accepted, executed, failed, and timed-out terminal states.
- Flyway V4 persists command type, JSON parameters, timestamps, response, and failure reason.
- Supported commands:
  - `REQUEST_STATUS`
  - `CHANGE_REPORTING_INTERVAL`
  - `RESTART_DEVICE`
  - `ENABLE_SENSOR`
  - `DISABLE_SENSOR`
  - `REQUEST_DIAGNOSTICS`
  - `CHANGE_SIMULATION_SCENARIO`
- `DeviceCommandExecutor` runs commands asynchronously with a managed scheduled thread pool and a five-second timeout.
- Commands are observable through the existing uniform API error shape and REST endpoints.

### Frontend operations

- The Commands placeholder is replaced with a real device/command form and command-history table.
- Command statuses are visibly distinguished across accepted, executed, failed, and timed-out states.
- The Commands and Simulator pages poll live processing metrics.

## APIs

- `POST /api/v1/devices/{id}/commands`
- `GET /api/v1/devices/{id}/commands`
- `GET /api/v1/commands`
- `GET /api/v1/commands/{id}`
- `GET /api/v1/operations/processing-metrics`

## Verification

Run:

```powershell
mvn -pl sentinel-core test
mvn -pl sentinel-backend -am -DskipTests compile
cd sentinel-frontend
npm test -- --run
npm run build
```
