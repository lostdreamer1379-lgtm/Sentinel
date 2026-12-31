# Engineering Decisions

| Decision | Rationale |
|---|---|
| Modular monolith | One deployable and a single bounded IoT operations domain do not justify distributed-service overhead. Packages maintain clear subsystem boundaries. |
| Framework-free core | Domain behavior can be compiled and tested without Spring, persistence, or HTTP concerns. |
| PostgreSQL with Flyway | Persistent operational history needs a real relational store and explicit, reviewable schema evolution. |
| Bounded telemetry queue and managed workers | Explicit capacity and backpressure avoid unbounded memory/thread growth; processing metrics make saturation observable. |
| Persisted simulation state plus runtime reconciliation | A process restart loses executor tasks, so persisted `RUNNING` state is reconciled when the application becomes ready. |
| Stateless HS256 bearer tokens | The separate SPA can authenticate without server sessions; the signing secret must be supplied out of band and contain at least 32 UTF-8 bytes. |
| Three API roles | `ADMIN` manages users/audit and all operations; `OPERATOR` performs operational mutations; `VIEWER` reads data only. Authorization is enforced by the backend, with matching UI affordances. |
| Audit records omit request bodies | Record actor, method, resource, outcome, and time without persisting payloads that may contain credentials or other sensitive values. |
| Health snapshots are persisted | Historical analytics need time-series health observations rather than reconstructing old scores from current device state. |

These choices are implementation notes, not claims that production deployment, PostgreSQL runtime behavior, or a full security assessment has been completed.
