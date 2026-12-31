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

- `GET /telemetry`, `GET /devices/{id}/telemetry`, `GET /sensors/{id}/telemetry`; sensor history supports `/sensors/{id}/telemetry/aggregate`. `DELETE /telemetry` permanently clears readings and cascades their anomaly/incident event references.
- `GET|POST /simulations`; `GET /simulations/{id}`; `POST /simulations/{id}/start`, `/pause`, `/resume`, `/stop`, `/scenario`. Stopping removes the simulation and its associated telemetry; `DELETE /simulations/history` removes inactive simulation records while preserving running and paused simulations.

## Monitoring and incidents

- `GET /anomalies` accepts optional device, severity, and active filters. `DELETE /anomalies/history` clears anomaly records and their incident links while preserving incident records. `GET /anomaly-rules` returns current rule states; all rules are enabled by default. `PUT /anomaly-rules/{rule}` accepts `{ "enabled": true|false }` and applies the change to subsequent telemetry processing or scheduled sweeps. Runtime toggles reset to the configured defaults after backend restart.
- `GET /anomaly-scheduling` returns the live anomaly dispatch queue, selected scheduling mode/algorithm, actual rolling 60-second metrics attributed to the active algorithm, and shadow estimates for FIFO, severity-with-aging, and per-device round-robin. Synchronous queue-saturation fallbacks are excluded from per-algorithm measurements and reported separately. `PUT /anomaly-scheduling` accepts `{ "mode": "AUTO"|"MANUAL", "algorithm": "FIFO"|"SEVERITY_AGING"|"DEVICE_ROUND_ROBIN" }`; selecting `MANUAL` pins the supplied algorithm, while `AUTO` returns control to adaptive selection. Manual selection is held in memory and resets to adaptive FIFO after backend restart.
- `GET /incidents` accepts optional device, severity, and status filters; `GET /incidents/{id}` reads detail.
- `POST /incidents/{id}/acknowledge`, `/investigate`, `/assign`, `/comments`, `/resolve`, `/reopen`. Actor and comment author are taken from the JWT, never from client-supplied identity fields.
- `DELETE /incidents` permanently clears all incident records, comments, and activity history. Anomaly records and telemetry are retained.
- `GET /analytics?window=24h|7d|30d&anomalyPage=0` returns the persisted-data analytics response with 10 anomaly-history rows per page; `historicalAnomalies` is the total for the selected window.

## Errors and operational notes

Authentication failures return 401; authorization failures return 403. Validation/domain failures use the uniform API error format. Analytics and Flyway V5 require PostgreSQL. The exact request DTOs are in each controller package; this guide intentionally does not duplicate every schema field.
