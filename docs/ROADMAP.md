# Sentinel — Roadmap

Eight phases, each building on the previous. No phase begins until the prior phase's completion criteria are met and reviewed. Full phase content is specified in the original product brief; this roadmap tracks status and links to each phase's detailed document in `docs/phases/`.

| Phase | Title | Status | Document |
|---|---|---|---|
| 1 | Foundation and Product Shell | **Complete** | [PHASE_1.md](phases/PHASE_1.md) |
| 2 | Java Core and Device Management | **Complete** | [PHASE_2.md](phases/PHASE_2.md) |
| 3 | Telemetry Engine and Virtual Device Simulator | **Complete** | [PHASE_3.md](phases/PHASE_3.md) |
| 4 | Monitoring, Device Health and Dashboard | **Complete** | [PHASE_4.md](phases/PHASE_4.md) |
| 5 | Anomaly Detection and Incident Management | **Complete** | [PHASE_5.md](phases/PHASE_5.md) |
| 6 | Concurrency, Performance and Device Operations | **Complete** | [PHASE_6.md](phases/PHASE_6.md) |
| 7 | Analytics, Security and Product Completion | Not started | — |
| 8 | Final Audit, Testing, Documentation and Release | Not started | — |

## Phase 5 — Anomaly Detection and Incident Management

Implemented end to end: deterministic anomaly rules and persisted records, correlated incident lifecycle and audit history, filtered REST APIs, scheduled stale/missed-heartbeat detection, an operator incident/anomaly UI, and the rebalanced six-factor device-health calculation. Verification details and the remaining backend test/runtime caveats are in [PHASE_5.md](phases/PHASE_5.md).

## Phase 6 — Concurrency, Performance and Device Operations

Implemented end to end: bounded telemetry ingestion, managed worker consumers, backpressure and latency metrics, persisted and asynchronously executed simulated device commands, command lifecycle history, live frontend metrics, and restart reconciliation for persisted running simulations.

## Dependency notes carried forward

- **Maven Wrapper (`mvnw`/`mvnw.cmd`) is not committed yet.** Generate it with `mvn -N io.takari:maven:wrapper -Dmaven=3.9.9`.
- `sentinel-backend` compiles against the real Spring/JPA dependencies, but backend unit tests that create Mockito mocks error on this environment's Java 25 runtime because the pinned Byte Buddy release supports only through Java 23. Run tests on Java 21.
- Simulations do not survive an application restart (unchanged from Phase 3 — see that phase's notes, still not addressed).
- Charted telemetry trends on the dashboard remain a planned refinement, not yet built — Phase 4 delivered real fleet counts and health scores but not time-series charts.
