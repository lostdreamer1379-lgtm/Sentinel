# Phase 7 — Analytics, Security and Product Completion

**Status: Implemented; authenticated analytics verification remains outstanding.**

## Delivered

- Added stateless HS256 JWT authentication, BCrypt password hashing, one-time initial administrator bootstrap, account provisioning, role changes, and account enable/disable management.
- Enforced `ADMIN`, `OPERATOR`, and read-only `VIEWER` access in the API. User administration and audit history are administrator-only; simulator, command, and mutation APIs are restricted to administrators and operators.
- Added persisted audit events for API mutations and administrative reads. Incident actor/comment identities now come from the authenticated account, not request payloads.
- Added persisted device status transitions and periodic device-health snapshots.
- Added analytics windows (`24h`, `7d`, `30d`) covering fleet uptime and health, telemetry volume and sensor trends, incidents, anomalies, problematic devices, and live processing metrics.
- Added analytics and account/audit views to the frontend, plus sign-in/bootstrap routes and role-aware navigation and controls.

## Verification

- `mvn -pl sentinel-backend -am -DskipTests compile` — passed.
- Targeted `SecurityConfigTest` and `AnalyticsWindowTest` — 4 tests passed.
- Frontend tests — 34 passed; `npm run build` and `npm run lint` passed.
- The full Maven test run passed all 121 core and 19 backend tests with `-Dnet.bytebuddy.experimental=true`.
- Flyway V1–V5 and Hibernate schema validation passed against local PostgreSQL. Authenticated analytics queries and end-to-end authentication flows remain unverified. See `LOCAL_HANDOFF.md`.

## Setup requirement

Set `SENTINEL_JWT_SECRET` to at least 32 UTF-8 bytes before starting the backend. Create the first account at `/bootstrap-admin`; this endpoint rejects requests after the first account exists.
