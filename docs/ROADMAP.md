# Sentinel — Roadmap

Eight phases, each building on the previous. No phase begins until the prior phase's completion criteria are met and reviewed. Full phase content is specified in the original product brief; this roadmap tracks status and links to each phase's detailed document in `docs/phases/`.

| Phase | Title | Status | Document |
|---|---|---|---|
| 1 | Foundation and Product Shell | **Complete** | [PHASE_1.md](phases/PHASE_1.md) |
| 2 | Java Core and Device Management | **Complete** | [PHASE_2.md](phases/PHASE_2.md) |
| 3 | Telemetry Engine and Virtual Device Simulator | **Complete** | [PHASE_3.md](phases/PHASE_3.md) |
| 4 | Monitoring, Device Health and Dashboard | **Complete** | [PHASE_4.md](phases/PHASE_4.md) |
| 5 | Anomaly Detection and Incident Management | Not started | — |
| 6 | Concurrency, Performance and Device Operations | Not started | — |
| 7 | Analytics, Security and Product Completion | Not started | — |
| 8 | Final Audit, Testing, Documentation and Release | Not started | — |

## Phase 5 preview — Anomaly Detection and Incident Management

Goal: a user can intentionally trigger an abnormal simulation and see an explainable anomaly and a correctly generated incident, with repeated abnormal readings correlating into one incident rather than creating unlimited duplicates.

Immediate next work:

- `Anomaly` domain entity + configurable detection rules in `sentinel-core` — threshold violations (already computable via `Sensor.evaluate`, unused by anything yet), spike detection, sustained violations, missing heartbeat (now detectable via `ConnectivityMonitor`), stale telemetry (now detectable via the health calculator's telemetry-freshness factor).
- `Incident` domain entity with the OPEN/ACKNOWLEDGED/INVESTIGATING/RESOLVED/REOPENED state machine, plus correlation logic so one ongoing abnormal condition updates one incident rather than spawning duplicates.
- Rebalancing `DeviceHealthCalculator`'s scoring formula to finally include active-anomaly and critical-incident penalties, exactly as that class's Javadoc already commits to doing when this phase arrives.
- REST APIs for `/api/v1/incidents` (list, acknowledge, comment, resolve, reopen) and anomaly listing.
- Frontend: Incidents page (replacing its Phase 1 placeholder) with severity filters, incident detail, and the acknowledge/investigate/resolve/reopen workflow — using the third visual reference (the incident management screenshot) as design direction, per the original product brief's Section 5.6/4.3.

## Dependency notes carried forward

- **Maven Wrapper (`mvnw`/`mvnw.cmd`) still not committed** — still blocked on Maven Central access, across Phases 1–4. First session with real network access should run `mvn -N io.takari:maven:wrapper -Dmaven=3.9.9`.
- **`sentinel-backend` still has not been compiled against real Spring/JPA dependencies, across four phases now.** Phase 4 extended the stub-annotation `javac` verification to cover the new `health` package (163 classes compiling cleanly as of Phase 4, including a `@Scheduled` connectivity sweep) — this remains type-correctness verification only. Running `mvn -pl sentinel-backend -am verify` on a machine with real Maven Central access is now overdue — see `docs/IMPLEMENTATION_LOG.md`'s Phase 4 Batch 5 entry for the full picture.
- `DeviceControllerTest`, `SimulationControllerTest`, and `HealthControllerTest` (all MockMvc + Mockito) are written but not executed — same reason.
- Simulations do not survive an application restart (unchanged from Phase 3 — see that phase's notes, still not addressed).
- Charted telemetry trends on the dashboard remain a planned refinement, not yet built — Phase 4 delivered real fleet counts and health scores but not time-series charts.
