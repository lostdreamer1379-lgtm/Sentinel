# API Documentation

All routes are under `/api/v1`. JSON errors use the backend `ApiError` response. Except status, bootstrap, and login, endpoints require `Authorization: Bearer <token>`.

## Authentication and authorization

- `POST /auth/bootstrap` — create the initial administrator; accepts `{ "username": "...", "password": "..." }`. Username must have at least 3 characters and password at least 12. Returns `201`; subsequent bootstrap attempts are rejected.
- `POST /auth/login` — accepts username/password and returns an access token and user.
- `GET /auth/me` — current account.
- `GET /auth/users`, `POST /auth/users`, `PATCH /auth/users/{id}` — administrator-only account management.
- `GET /audit-events?limit=100` — administrator-only recent audit records.

All roles may read API data. `ADMIN` and `OPERATOR` may mutate operational data. User and audit routes are restricted to `ADMIN`. `VIEWER` is read-only. The API is authoritative; frontend hiding is not an authorization boundary.

## Device and operations routes

- `GET|POST /devices`; `GET|PUT /devices/{id}`; `PATCH /devices/{id}/name`; `DELETE /devices/{id}` (archive).
- `POST /devices/{id}/enable`, `/disable`; `GET|POST /devices/{id}/sensors`; `DELETE /devices/{id}/sensors/{sensorId}`.
- `POST /devices/{id}/commands`; `GET /devices/{id}/commands`; `GET /commands`; `GET /commands/{id}`.
- `GET /devices/{id}/health`; `GET /fleet/summary`; `GET /operations/processing-metrics`.

## Telemetry and simulation

- `GET /telemetry`, `GET /devices/{id}/telemetry`, `GET /sensors/{id}/telemetry`; sensor history supports `/sensors/{id}/telemetry/aggregate`.
- `GET|POST /simulations`; `GET /simulations/{id}`; `POST /simulations/{id}/start`, `/pause`, `/resume`, `/stop`, `/scenario`.

## Monitoring and incidents

- `GET /anomalies` accepts optional device, severity, and active filters; `GET /anomaly-rules` returns configured rules.
- `GET /anomaly-scheduling` returns the live anomaly dispatch queue, selected scheduling mode/algorithm, measured processing metrics, and shadow estimates for FIFO, severity-with-aging, and per-device round-robin. `PUT /anomaly-scheduling` accepts `{ "mode": "AUTO"|"MANUAL", "algorithm": "FIFO"|"SEVERITY_AGING"|"DEVICE_ROUND_ROBIN" }`; selecting `MANUAL` pins the supplied algorithm, while `AUTO` returns control to adaptive selection. Manual selection is held in memory and resets to adaptive FIFO after backend restart.
- `GET /incidents` accepts optional device, severity, and status filters; `GET /incidents/{id}` reads detail.
- `POST /incidents/{id}/acknowledge`, `/investigate`, `/assign`, `/comments`, `/resolve`, `/reopen`. Actor and comment author are taken from the JWT, never from client-supplied identity fields.
- `GET /analytics?window=24h|7d|30d` returns the persisted-data analytics response.

## Errors and operational notes

Authentication failures return 401; authorization failures return 403. Validation/domain failures use the uniform API error format. Analytics and Flyway V5 require PostgreSQL. The exact request DTOs are in each controller package; this guide intentionally does not duplicate every schema field.
