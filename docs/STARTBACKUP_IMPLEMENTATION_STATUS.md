# Sentinel Implementation Handoff

## Why this document exists

This is the `startbackup` handoff for the current Sentinel work. It records the implemented feature state, the files that carry it, what is deliberately future-only, the current Analytics fix, and the remaining verification needed so another AI can continue without treating mock/shadow data as live or overwriting unfinished work.

## Current working state

- Repository: `lostdreamer1379-lgtm/Sentinel`
- Branch: `phase8`
- The worktree has numerous **uncommitted** changes from the ongoing implementation. Do not reset, checkout, or discard them. Inspect `git status` before making further changes.
- The repository's documentation directory is `docs/` (not `doc/`).
- Backend tests must be run on this Java 25 environment with the Mockito/Byte Buddy experimental flag. From PowerShell, quote the property argument:

  ```powershell
  mvn -pl sentinel-backend -am test '-Dnet.bytebuddy.experimental=true'
  ```

- The command above passed after the Analytics SQL correction: **122 core tests and 24 backend tests passed**. An unflagged run failed in Mockito mock setup on Java 25; it did not identify an application test assertion failure.
- `mvn -pl sentinel-backend -am package '-DskipTests'` also passed and rebuilt `sentinel-backend/target/sentinel-backend.jar`.
- At the time this handoff was written, a database-backed authenticated Analytics request had not yet been run after rebuilding. Passing unit tests do not establish that the Analytics SQL succeeds against the local PostgreSQL data.

## Recent Analytics error and source fix

The reported Analytics screen showed “Analytics unavailable” and “An unexpected error occurred.” The request flow is:

`AnalyticsPage` → `useAnalytics(window)` → `fetchAnalytics()` → `GET /api/v1/analytics?window=...` → `AnalyticsController` → `AnalyticsService.summarize`.

The backend's generic 500 response is produced by `GlobalExceptionHandler`; unauthenticated probes return 401 by design and do not diagnose the signed-in page's failure.

The Analytics device-uptime SQL had `FILTER` inside `SUM(EXTRACT(...))`, applying the aggregate filter to the scalar `EXTRACT` expression rather than to `SUM`. It is now composed as:

```sql
COALESCE(
  SUM(EXTRACT(EPOCH FROM (s.end_at - s.start_at)))
    FILTER (WHERE s.status = 'ONLINE'),
  0
)
```

The correction is in `sentinel-backend/src/main/java/com/sentinel/backend/analytics/AnalyticsService.java`. Backend tests and packaging passed after the edit. The remaining step for this issue is a real authenticated request against the configured PostgreSQL database for `24h`, `7d`, and `30d`, followed by checking the Analytics page in the browser. If a request still fails, inspect the backend exception log and actual database schema before making another speculative SQL change.

## Implemented product features in the current work stream

### Anomaly scheduling

- Incidents has a Scheduling view with `FIFO`, `SEVERITY_AGING`, and `DEVICE_ROUND_ROBIN` policies.
- The scheduler supports adaptive `AUTO` selection and user-pinned `MANUAL` selection. Manual selection is in-memory and resets to adaptive FIFO after backend restart.
- The scheduler response includes live queue state, selected mode/algorithm, selected-algorithm actual rolling 60-second measurements, and shadow estimates for comparing candidate policies.
- Shadow estimates are not actual dispatch measurements. Actual per-policy metrics are attributed to the policy used when an incident is dequeued; synchronous queue-saturation fallbacks are excluded from per-policy actuals and reported separately.
- Dashboard → Platform Status includes a Scheduling tab that reflects the selected algorithm and its live details.
- Backend routes: `GET /api/v1/anomaly-scheduling`; `PUT /api/v1/anomaly-scheduling` with `mode` and `algorithm`.

Key files:

- `sentinel-backend/src/main/java/com/sentinel/backend/anomaly/AnomalyIncidentScheduler.java`
- `sentinel-backend/src/main/java/com/sentinel/backend/anomaly/AnomalyActiveAlgorithmMetrics.java`
- `sentinel-backend/src/main/java/com/sentinel/backend/anomaly/AnomalySchedulingSnapshot.java`
- `sentinel-frontend/src/components/incidents/AnomalySchedulingView.tsx`
- `sentinel-frontend/src/components/dashboard/DashboardSchedulingPanel.tsx`
- `sentinel-frontend/src/pages/IncidentsPage.tsx`
- `sentinel-frontend/src/pages/DashboardPage.tsx`

### Detection-rule toggles

- Incidents → Detection Rules exposes an enable/disable control for each rule. All configured rules are enabled by default.
- The protected API returns current runtime state and accepts `PUT /api/v1/anomaly-rules/{rule}` with `{ "enabled": true|false }`.
- Runtime evaluation snapshots enabled rules for each event/sweep so each evaluation uses a consistent enabled set.
- This is runtime state only. Changes reset on backend restart to the YAML-configured defaults.

Key files:

- `sentinel-core/src/main/java/com/sentinel/core/anomaly/AnomalyDetectionService.java`
- `sentinel-backend/src/main/java/com/sentinel/backend/anomaly/AnomalyController.java`
- `sentinel-backend/src/main/java/com/sentinel/backend/anomaly/AnomalyQueryService.java`
- `sentinel-backend/src/main/java/com/sentinel/backend/anomaly/AnomalyRuleResponse.java`
- `sentinel-backend/src/main/java/com/sentinel/backend/anomaly/AnomalyRuleUpdateRequest.java`
- `sentinel-frontend/src/components/incidents/DetectionRulesPanel.tsx`
- `sentinel-frontend/src/hooks/useIncidents.ts`
- `sentinel-backend/src/main/resources/application.yml`

### Anomaly notification feed

- The header bell displays detailed anomaly notifications in the in-app feed.
- The feed polls active anomalies every two seconds, keeps up to 50 entries per username in `localStorage`, and seeds an initial baseline to avoid treating pre-existing anomalies as new.
- New notifications are suppressed while a focused/visible Sentinel window is on the Incidents queue. This state is shared across tabs/windows using browser storage.
- This is **in-app polling**, not native OS push. Since it polls active anomalies, an anomaly that starts and resolves between polls can be missed. Do not describe this as guaranteed delivery or background push.

Key files:

- `sentinel-frontend/src/components/layout/NotificationBell.tsx`
- `sentinel-frontend/src/components/layout/Header.tsx`
- `sentinel-frontend/src/components/layout/AppShell.tsx`
- `sentinel-frontend/src/pages/IncidentsPage.tsx`

### Physical-device integration

- A detailed future implementation guide exists at `docs/PHYSICAL_HARDWARE_INTEGRATION.md`, including the intended device/sensor ingestion design and an Arduino/DHT11-style ambient-temperature example.
- Real hardware ingestion has **not** been implemented. The separate physical-hardware menu area is intentionally presented as future implementation; simulated telemetry must not be represented as physical-device telemetry.

### Analytics and existing platform baseline

- Analytics is implemented as a protected persisted-data API and UI for fleet uptime/health, telemetry volume/trends, incidents, sensor trends, problematic devices, recent anomalies, and processing metrics.
- The endpoint supports `24h`, `7d`, and `30d`. It depends on PostgreSQL tables populated by the migrations and live application data; an empty data window can legitimately yield empty/zero series.
- The current source change fixes the uptime aggregation filter syntax. Authenticated PostgreSQL/browser verification remains open as described above.
- The existing repository contains Phases 1–8 implementation and documentation for the platform baseline, including device management, simulation, telemetry, anomaly/incident operations, authentication/roles, audit, and analytics. For foundational architecture and phase status, read `docs/ARCHITECTURE.md`, `docs/ROADMAP.md`, and `docs/phases/PHASE_8.md`.

## Current modified worktree

The recent uncommitted changes include:

- Backend: Analytics SQL; anomaly controller/query/response/scheduler and new active-metrics/update-request classes; scheduler and controller tests.
- Core: anomaly rule runtime state and tests.
- Frontend: incidents scheduling and rule controls, shared notification feed, Dashboard scheduling tab, related hooks/types/API clients/tests.
- Documentation: API docs and this handoff.
- `sentinel-frontend/tsconfig.app.tsbuildinfo` is also modified; it is generated build state and was already modified before the latest Analytics work. Do not discard it without confirming its status and need.

Use `git status --short` and inspect the existing diff before editing. The list above is a summary, not permission to overwrite other changes.

## Remaining work, in priority order

1. **Verify the Analytics fix against PostgreSQL.** Start the rebuilt backend with its normal local configuration, authenticate using an existing application account without exposing or recording its token, and request all three Analytics windows. Confirm `200` and valid response shape. Check the browser Analytics page. If it returns 500, use backend logs to identify the exact failing statement/schema mismatch.
2. **Re-check current services and UI.** Confirm the backend and frontend are running against the rebuilt code, and that Dashboard scheduling, manual/automatic scheduling selection, rule toggles, and the bell behave as described after refresh.
3. **Run targeted frontend checks if frontend files change.** Prior completed checks for the surrounding feature work included frontend tests, ESLint, and production build; repeat the appropriate checks after any new frontend edits.
4. **Do not implement physical hardware now unless explicitly requested.** Follow the existing integration guide when that future work is authorized; the guide is a plan, not evidence that hardware support already exists.

## Useful API and behavior notes

- API data routes require a bearer JWT. Public exceptions include status and auth bootstrap/login routes; a 401 without a token is expected.
- `VIEWER` is read-only. `ADMIN` and `OPERATOR` may mutate operational data; user/audit administration is more restricted.
- Scheduler manual selection and detection-rule toggles are in-memory and are not persisted across backend restart.
- The analytics and notification features should be described with their actual limitations: persisted backend data for Analytics, polling-based in-app notifications, shadow scheduler estimates versus selected-policy actuals.

## Handoff instructions

Start by reading this document, then inspect `git status --short`, `AnalyticsService.java`, and the current backend/frontend logs. Preserve all existing uncommitted work. Complete the authenticated Analytics verification before declaring the screenshot issue resolved; do not infer success solely from the compiling JAR or unit tests.
