# Physical Hardware Integration — Implementation Specification

## Status and purpose

**Status: planned; not implemented.** This document is the implementation contract for adding real physical IoT device connectivity to Sentinel. The Hardware Integration page in the frontend is informational only. It must not claim that a device is connected, provision credentials, accept readings, or issue physical commands until the corresponding backend work is complete.

This guide is written to be actionable by a future implementer or AI agent without relying on undocumented assumptions. Read the current code paths and invariants below before changing the system.

## 1. User-visible goal

An administrator or operator should be able to:

1. Register a physical device and configure its sensors in Sentinel.
2. Provision a device-scoped credential without exposing a user account token.
3. Configure device firmware or an edge gateway to send authenticated readings to Sentinel.
4. See accepted readings, device liveness, health, anomalies, incidents, and analytics in existing pages.
5. Send only supported commands to physical devices and see honest delivery/acknowledgment/failure states.
6. Revoke or rotate a device credential and safely decommission a device.

The first release should support one transport end-to-end (recommended: HTTPS from a device or gateway). Keep transport-specific code behind an adapter so MQTT can be added without rewriting telemetry validation, persistence, anomaly detection, or UI state.

## 2. Current implementation facts — do not assume these are already done

- Device registration and sensor configuration are implemented in `sentinel-backend/.../device/DeviceController.java` and the Devices UI. They create Sentinel database records; they do not contact hardware.
- `sentinel-core/.../telemetry/TelemetrySource.java` has `SIMULATOR` and `DEVICE` provenance values. Having `DEVICE` in the enum is **not** an ingestion API.
- The only current writer found is `SimulationRunner`, which calls `TelemetryIngestionEngine.submitAndWait(..., TelemetrySource.SIMULATOR)`.
- `TelemetryController` currently exposes GET/query and aggregate endpoints only. There is no physical-device POST-ingestion route and no MQTT/CoAP broker consumer.
- `TelemetryIngestionEngine` has a bounded queue (capacity 10,000), four workers, and a synchronous `submitAndWait` that waits at most two seconds. It reports queue saturation/timeouts as `Rejected`; do not bypass the engine or write telemetry directly through JPA.
- `TelemetryProcessingService.process` validates operational device and enabled sensor, validates values/timestamps, detects duplicates and out-of-order events, persists accepted readings, updates the device heartbeat, and notifies the event observer for accepted in-order events. This shared service is the single processing path for simulator and device telemetry.
- `DeviceCommandController` accepts commands, but `DeviceCommandExecutor` currently simulates their results locally. `RESTART_DEVICE` is a simulated response; interval/scenario commands affect simulations. No physical transport, command delivery queue, or device acknowledgment protocol exists.
- `ApiAuthorizationManager` currently authorizes human JWT roles (`ADMIN`, `OPERATOR`, `VIEWER`). Device credentials/principals do not exist. Do not give device firmware an administrator/operator password or JWT.
- `DeviceType` describes form factor (for example `WEARABLE` or `GATEWAY`), not whether a device is simulated or physical. Do not overload it to represent connection mode.
- `docs/API_DOCUMENTATION.md` documents the current API. Update it only when the new endpoints actually ship; this specification is not a claim that those endpoints exist.

Relevant current source files:

| Concern | Existing source |
|---|---|
| Device and sensor HTTP API | `sentinel-backend/src/main/java/com/sentinel/backend/device/DeviceController.java`, request/response records in the same package |
| Telemetry API (read-only today) | `sentinel-backend/src/main/java/com/sentinel/backend/telemetry/TelemetryController.java` |
| Bounded ingestion | `sentinel-backend/src/main/java/com/sentinel/backend/telemetry/TelemetryIngestionEngine.java` |
| Shared validation/persistence flow | `sentinel-core/src/main/java/com/sentinel/core/telemetry/TelemetryProcessingService.java` |
| Simulator's ingestion caller | `sentinel-backend/src/main/java/com/sentinel/backend/simulation/SimulationRunner.java` |
| User JWT authorization | `sentinel-backend/src/main/java/com/sentinel/backend/config/SecurityConfig.java` and `ApiAuthorizationManager.java` |
| Simulated command handling | `sentinel-backend/src/main/java/com/sentinel/backend/command/DeviceCommandController.java` and `DeviceCommandExecutor.java` |
| Device registration and fleet UI | `sentinel-frontend/src/pages/DevicesPage.tsx`, `components/devices/DeviceRegistrationForm.tsx`, `components/devices/DeviceTable.tsx` |
| Frontend menu and routes | `sentinel-frontend/src/components/layout/nav-items.ts`, `components/layout/Sidebar.tsx`, `src/App.tsx` |

## 3. Architecture and invariants

### 3.1 Keep the system boundaries

Implement physical connectivity as an adapter at the backend edge:

```text
physical sensor/controller
       ↓ device firmware or edge gateway
transport adapter (HTTPS first; MQTT bridge later)
       ↓ authenticated, validated request
device-ingestion application service
       ↓
TelemetryIngestionEngine
       ↓
TelemetryProcessingService (shared simulator/device pipeline)
       ↓
existing persistence, observer, anomaly/incident, health and analytics flows
```

Keep transport parsing, credentials, and network retry policy out of `sentinel-core`. `sentinel-core` remains framework-independent. The backend owns Spring Security, HTTP/MQTT clients, credential persistence, and transport orchestration.

### 3.2 Non-negotiable invariants

- Every reading from hardware passes through `TelemetryIngestionEngine` and `TelemetryProcessingService`; never insert a `TelemetryEventEntity` directly from a controller, scheduler, broker listener, or gateway.
- The backend, not the client, sets the persisted source to `TelemetrySource.DEVICE`. A client must not be able to label arbitrary data as simulator data or impersonate another device.
- Derive the device identity from an authenticated device principal/credential. Do not trust a submitted `deviceId` as proof of identity.
- Resolve each `sensorId` under the authenticated device. A valid device credential cannot submit for another device or another device's sensor.
- Preserve `sequenceNumber` and event timestamp for duplicate and out-of-order handling. Require UTC RFC 3339/ISO-8601 timestamps.
- Bound payload sizes, batches, queue use, retries, and command delivery. Surface saturation and errors; do not silently drop data or return success-shaped responses.
- Device identities and credentials are separate from human user identities and roles.
- Keep simulator functionality intact. Simulation lifecycle and simulator-only commands must not accidentally run on physical devices.

## 4. Recommended staged delivery

Do not implement every transport and command family in one change. Deliver in independently testable stages:

1. **Connection model and security:** explicitly distinguish simulated and physical devices; add device credentials and revocation/rotation.
2. **HTTPS telemetry MVP:** provision one physical device or gateway, ingest one reading at a time through the shared pipeline, and expose its source in the Telemetry UI.
3. **Fleet/UI lifecycle:** show physical/simulated mode, credential state (never the secret), last contact, and onboarding instructions. Make empty/error states explicit.
4. **Command delivery:** only after telemetry is reliable, deliver explicitly supported commands and process device acknowledgments.
5. **MQTT adapter (optional):** add a broker consumer that maps authenticated broker identity and normalized messages into the same ingestion application service. Do not put MQTT logic in core or create an alternate persistence path.

Use the device model, protocol, network constraints, expected event rate, and command/actuator requirements supplied by the product owner to finalize transport details. Do not invent a hardware model or claim hardware-in-the-loop tests passed without actual hardware.

## 5. Device connection model and persistence

### 5.1 Simulated vs physical

Add an explicit connection mode, for example `SIMULATED` and `PHYSICAL`, with backward-compatible default `SIMULATED` for existing rows and existing API clients. Do not encode this in `DeviceType`.

Choose a model consistent with the existing domain/entity/mapper/repository pattern:

- Either add a domain field and migration-backed column to `Device`, updating registration/update DTOs, mapper, frontend types, and tests; or
- Model connection/provisioning separately in a `DeviceConnection` aggregate/table if transport metadata and lifecycle need to evolve independently.

For either choice, specify the default for old devices in the migration and ensure current simulator flows continue to work. A physical device must not be silently presented as a simulator.

### 5.2 Credential records

Add a device credential entity/table with at least:

- credential ID/key ID and owning device ID (foreign key);
- one-way hash/digest of a randomly generated high-entropy secret, never the cleartext;
- created, last-used, expiry (if configured), and revoked timestamps;
- credential status and allowed purpose/scopes.

Generate the secret with a cryptographically secure random source. Show it once at provisioning/rotation, never again. Store only its digest; compare in constant time. Never log the secret, request authorization header, or full credential. Index credential ID and device ID; enforce uniqueness and foreign-key integrity.

Credential management must support create/provision, list metadata, revoke, and rotate. Rotation should allow an intentional overlap window only if explicitly designed; otherwise revoke the old key atomically after issuing the new one. Revocation must prevent the next request from being accepted.

Do not add an unauthenticated route that returns a reusable secret. Credential-management endpoints require an authenticated `ADMIN` or `OPERATOR` according to the final policy, with audit events. Decide and document whether only `ADMIN` can provision/revoke.

## 6. Device authentication and authorization

### 6.1 Separate device authentication

The current Spring resource server expects user JWT bearer tokens. Do not send these user tokens to devices and do not make device credentials look like existing user JWTs.

Introduce an explicit device authentication mechanism, for example a dedicated `Authorization: Device <key-id>.<secret>` scheme on a device-agent route namespace. Implement a Spring authentication filter/provider that:

1. Parses the scheme strictly and rejects malformed/oversized values.
2. Loads the credential by key ID, checks revocation/expiry, verifies the secret digest in constant time, and resolves its owning device.
3. Creates a device-specific authenticated principal that carries only the authorized device ID and allowed scopes.
4. Never falls back to human authentication or grants general `/api/v1/**` access.
5. Produces standard JSON 401/403 errors without disclosing whether a key ID exists.

Alternatively, use mutual TLS for controlled deployments, but still map a verified client certificate to one device identity and keep authorization device-scoped.

Update the authorization manager so:

- human user JWT rules remain unchanged;
- a device principal can call only the exact agent telemetry, heartbeat, and command-ack endpoints allowed by its scopes;
- a device principal cannot access device administration, users, audit records, analytics, incidents, or arbitrary GET APIs;
- endpoints reject missing/invalid credentials and correct credentials for the wrong device/scope.

Add login-failure/rate-limiting protections and redact credentials from application, proxy, and audit logs. Add TLS deployment requirements; CORS is a browser policy, not device authentication.

## 7. HTTPS telemetry ingestion MVP

### 7.1 Endpoint contract (proposed, not current)

Use a distinct agent route, such as:

```http
POST /api/v1/device-agent/telemetry
Authorization: Device <key-id>.<secret>
Content-Type: application/json
```

Example request:

```json
{
  "sensorId": "sensor-uuid",
  "value": 21.75,
  "eventTimestamp": "2026-12-31T11:00:00Z",
  "sequenceNumber": 4281
}
```

The authenticated principal determines `deviceId`; do not accept it in the body. `sensorId` must belong to that device. The unit comes from the registered sensor; do not trust a client-supplied unit. Server code passes `TelemetrySource.DEVICE`.

Validate:

- sensor ID syntax and ownership;
- finite numeric values (reject NaN/infinity);
- supported timestamp syntax, allowed clock skew/future bounds, and required/optional timestamp policy;
- optional non-negative/monotonic sequence semantics (document wrap/reset behavior);
- payload content type and body size;
- device operational state and sensor enabled state via the shared service.

Return an explicit result per request: accepted/out-of-order accepted, duplicate, validation rejection, unknown/disabled sensor, inactive device, or queue overload. Use appropriate 2xx/4xx/429 responses and stable machine-readable error codes. Do not return `200 OK` for a rejected event.

### 7.2 Service flow

Add a web DTO and service in the backend telemetry/agent boundary. The service must:

1. Obtain device identity from the authenticated principal.
2. Validate request shape at the HTTP boundary (Jakarta validation).
3. Call `TelemetryIngestionEngine.submitAndWait(deviceId, sensorId, value, timestamp, sequence, TelemetrySource.DEVICE)`.
4. Translate `TelemetryProcessingResult` exhaustively into response status/body. Do not infer success from no exception.
5. Update credential last-used metadata without storing secrets or blocking worker threads unnecessarily.
6. Emit metrics for accepted, duplicate, rejected, timeout, invalid-auth, and backpressure outcomes.

Because `submitAndWait` waits up to two seconds and the queue is finite, begin with a single-reading request or enforce a small bounded batch and bounded aggregate wait. Do not run an unbounded loop of synchronous submissions from one HTTP request. If field measurements require higher throughput, extend the engine with a bounded asynchronous/batch interface and explicit acknowledgment semantics; do not just increase queue capacity without load testing.

### 7.3 Idempotency, retries, and timestamps

- Document that clients retry transient network/429/5xx failures with exponential backoff and jitter; cap retries and preserve the original event timestamp/sequence.
- A retry of the same event must be safely reported as duplicate, not treated as an additional reading.
- Do not retry permanent validation/auth/unknown-sensor errors indefinitely.
- Define sequence reset behavior after device reboot. A timestamp/sequence combination must not accidentally collapse distinct readings.
- Device time quality matters: firmware should use UTC synchronized time when available; the server's received time remains authoritative for freshness/heartbeat.

## 8. Heartbeats and online state

Accepted telemetry already updates `Device.lastSeenAt` through `TelemetryProcessingService`. Reuse this behavior; do not implement a second heartbeat write in the telemetry controller.

Add a separately authenticated heartbeat endpoint only if hardware can be healthy while not sending sensor readings (for example, sparse sampling or command-only devices). It should record server receipt time, be rate limited, and update the same liveness source consumed by `ConnectivityMonitor`. Define what a heartbeat means and avoid letting a device keep itself online with unauthenticated or arbitrary traffic.

Check `ConnectivityMonitor` thresholds, scheduler cadence, disabled/archived state behavior, and health scoring before choosing a heartbeat interval. Add tests for online→offline transitions and heartbeat recovery.

## 9. MQTT/other transport extension

For MQTT, use an external broker or an explicitly configured broker dependency; neither exists today. Add:

- TLS broker connection and per-device broker identities/ACLs; no shared fleet-wide secret;
- topic conventions scoped by device, e.g. `sentinel/v1/devices/{deviceId}/telemetry` and a separate command/ack namespace;
- strict JSON/schema and message-size validation;
- mapping from broker identity to device identity (do not trust topic alone);
- bounded listener concurrency and queue behavior;
- QoS/retained-message policy; telemetry should generally not use retained state as new event data;
- reconnect/backoff, duplicate handling, and dead-letter/diagnostic visibility;
- graceful broker shutdown and health metrics.

MQTT listener code must call the same device-ingestion application service as HTTPS. MQTT is an optional adapter, not a second telemetry persistence implementation. CoAP or vendor gateways should follow the same adapter rule.

## 10. Physical command delivery

Do not present current simulated command results as hardware actions. Implement physical command delivery as a separate capability-aware path.

### 10.1 Capability and state model

- Define which command types each physical device/firmware version supports. `CHANGE_SIMULATION_SCENARIO` is simulator-only.
- Reject unsupported commands before dispatch, with a clear persisted failure/result.
- Keep a durable command ID and use it as an idempotency/correlation ID across transport retries.
- Distinguish `ACCEPTED/QUEUED`, `SENT`, `ACKNOWLEDGED/EXECUTED`, `FAILED`, and `TIMED_OUT` as appropriate. Do not report `EXECUTED` merely because a gateway accepted a publish.
- Persist command state before dispatch (transactional outbox is recommended to avoid losing an accepted command between database commit and transport publish).

### 10.2 Delivery and acknowledgment

Introduce a `DeviceCommandTransport` boundary with implementations for the existing simulator and the selected physical transport. The physical implementation should publish/dispatch asynchronously and record delivery errors. Device acknowledgment must authenticate as the same device, reference a known pending command, and include a bounded result/error payload. Reject acknowledgments from another device or for terminal/unknown commands.

Replace the fixed five-second in-process timeout with a configurable, transport-aware timeout and durable recovery strategy. Define retry policy, maximum attempts, duplicate publish handling, offline queue behavior, and what happens after backend restart. Never retry dangerous actuator commands blindly without a documented idempotency/safety contract.

### 10.3 Safety

- Require role authorization for humans issuing commands and audit who requested each action.
- Enforce device/command capability and parameter validation server-side.
- Clearly show when a command is queued versus confirmed by hardware.
- Add command rate limits and operator confirmation for high-impact actuator commands if applicable.
- Do not enable remote restart/actuation for all device types by default.

## 11. Frontend behavior

The current `Hardware Integration` menu entry is a **future-only informational page**. Keep it explicitly marked as not implemented until APIs and tests ship. Do not add fake connection cards or fabricated device status.

When implementation begins:

- add or extend device registration with explicit simulated/physical mode and transport metadata;
- add a provision flow that displays a generated secret once with copy/download instructions and a warning that it cannot be retrieved later;
- show credential metadata, last contact, connection state, and supported capabilities; never render stored hashes/secrets;
- explain how to configure firmware/gateway and where to find endpoint/payload documentation;
- show actionable ingestion/credential errors without exposing secrets;
- preserve existing simulator UI for simulated devices and prevent users from starting simulator workflows on physical devices;
- use role-aware controls and backend authorization as the security boundary.

Keep the current placeholder page honest; it can link users to the repository procedure by displaying `docs/PHYSICAL_HARDWARE_INTEGRATION.md`, but do not assume repository Markdown is served as a frontend URL.

## 12. Configuration and operations

Add typed, validated Spring configuration for only the chosen transport settings. Do not commit credentials. Document environment variables and safe local defaults in `.env.example`/setup docs, but never supply production secret values.

For deployment:

- expose the API through HTTPS; restrict the database to trusted backend networks;
- configure exact CORS origins for browsers (device-to-server traffic is not governed by CORS);
- use a secret manager for credential-signing/encryption keys and broker credentials;
- rotate TLS certificates, device secrets, and broker credentials;
- set request/body/rate limits at both reverse proxy and application layers;
- define retention for telemetry, credentials, command history, and audit records;
- alert on ingestion rejects/backpressure, invalid credentials, stale devices, and command timeouts;
- redact secrets and sensitive payloads from logs and traces.

## 13. Testing plan

### Core and service tests

- Shared pipeline still validates, de-duplicates, persists, marks out-of-order events, updates heartbeat, and notifies observers for device source.
- Device principal cannot submit for another device or a sensor on another device.
- Device, sensor, sensor-enabled, and operational-status validation returns the expected result.
- Repeated sequence/timestamp is duplicate; malformed, infinite, invalid timestamp and invalid sequence inputs are rejected.
- Queue-full and processing timeout are surfaced explicitly.
- Simulator tests remain green and continue to set `SIMULATOR`; real ingestion sets `DEVICE`.

### Backend web/security tests

- Missing, malformed, expired, revoked, and incorrect device credentials return 401.
- Correct credentials access only permitted agent routes; user-only and admin routes return 403.
- Human JWT role behavior remains unchanged.
- Payload limits, schema validation, sensor ownership, and response mappings are verified.
- Credential create/rotate/revoke tests prove cleartext is shown only once and never persisted/logged.
- Migration tests verify existing device rows become simulated and foreign keys/indexes/uniqueness work on PostgreSQL.
- Command dispatch/ack tests cover unsupported command, wrong device acknowledgment, duplicate acknowledgment, retry, offline, timeout, and restart recovery.

### Frontend tests

- Hardware navigation route is authenticated and visible according to product policy.
- Future page says physical hardware is not connected and offers no active provisioning/command action.
- Once implemented: create/revoke credentials, telemetry source/status rendering, role restrictions, and API error states are tested.

### Integration and hardware-in-loop

- Run against PostgreSQL, not only mocked repositories; validate Flyway and transaction behavior.
- Run backend + frontend browser workflows with a local gateway emulator.
- Verify one actual board/sensor only after hardware, firmware, network, and credentials are provided. Record device model, firmware, transport, test conditions, and observed data. Do not mark HIL tests passed based on simulator tests.
- Load-test expected peak readings and concurrent devices; verify queue saturation, latency, memory, graceful shutdown, and recovery.

## 14. Definition of done

Physical telemetry integration is not complete until all applicable items are true:

- [ ] Physical/simulated mode is explicit and backward-compatible.
- [ ] Device-scoped credentials can be issued once, rotated, revoked, and authenticated securely.
- [ ] No device credential has broad human API access; authorization is tested.
- [ ] A physical reading passes through the exact shared bounded telemetry pipeline and is persisted as `DEVICE`.
- [ ] Duplicate, out-of-order, invalid, queue-full, offline, and unauthorized cases are observable and correctly reported.
- [ ] A hardware-originated reading appears in Telemetry and the dashboard; health, anomalies/incidents, and analytics reflect it.
- [ ] Device liveness does not rely on an untrusted client-controlled timestamp.
- [ ] Simulator behavior is unchanged and isolated from physical-device workflows.
- [ ] Any shown physical command is actually delivered and acknowledged by a supported device, or is explicitly labeled unsupported/queued/failed.
- [ ] Database migrations, backend tests, frontend tests, lint, build, and PostgreSQL integration checks pass.
- [ ] Setup, API, threat model, transport configuration, operations, and device onboarding docs are updated.
- [ ] Hardware-in-the-loop claims are backed by a recorded test using actual hardware.

## 15. Questions to resolve before coding a specific transport

Do not block the generic HTTPS MVP on these if a gateway can normalize data, but obtain answers before selecting hardware-specific behavior:

- Which board/device models and firmware languages are in scope?
- What sensor buses/protocols are used (GPIO, I2C, SPI, UART, Modbus, vendor SDK)?
- Is there a gateway, or does each device reach the backend directly?
- What network is available (LAN, cellular, intermittent/offline, proxy)?
- Expected devices, sensors per device, sample frequency, payload size, and peak event rate?
- Is remote actuation required, and which commands are safe/idempotent?
- What device identity/PKI or secure key storage exists on the hardware?
- Is MQTT required, and who operates the broker?

