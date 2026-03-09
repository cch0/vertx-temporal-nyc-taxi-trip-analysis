# Project Plan

## Architecture: Vert.x Verticles + Temporal Workflows + ClickHouse JDBC

### Core Design Decisions
1. **Vert.x event-driven model** — Verticles communicate via EventBus. HTTP requests publish messages; workflow handlers consume them.
2. **Temporal for orchestration** — fan-out/fan-in pattern with `Async.function()` + `Promise.allOf()`. Activities do the heavy lifting (ClickHouse queries).
3. **Blocking isolation** — Temporal activity threads handle blocking JDBC calls. `vertx.executeBlocking()` wraps blocking Temporal `getResult()` calls to keep the event loop clear.
4. **No signals** — workflow takes a fixed `ReportRequest` at start. Signals are event delivery (pub/sub) and don't fit here where all inputs are known upfront.

### Components
- **`AppVerticle`** — HTTP server (port 8080), Router with POST/GET routes, publishes/requests via EventBus
- **`WorkflowVerticle`** — Temporal client, worker factory, worker registration, EventBus consumers
- **`AnalysisMessageHandler`** — EventBus handler for `"analysis"` address, starts workflow async via `WorkflowClient.start()`
- **`WorkflowResultHandler`** — EventBus handler for `"report"` address, retrieves workflow result via `executeBlocking()` + `WorkflowStub.getResult()`
- **`WorkflowStatusCheckerHandler`** — EventBus handler for `"status"` address, checks workflow execution status via `stub.describe().getStatus()`, catches `WorkflowNotFoundException`
- **`Constants`** — shared constants (`ANALYSIS_WORKFLOW_ID`, `WORKFLOW_ID`, `STATUS`)
- **`AnalyticalReportWorkflowImpl`** — fans out 3 activities, waits, assembles report
- **`ReportActivityImpl`** — 3 ClickHouse JDBC queries (monthly volumes, zone fare stats, peak hours)

### EventBus Pattern
```
POST /api/analysis → request("status", workflowId) → WorkflowStatusCheckerHandler → stub.describe()
                   → if running: 409
                   → else: publish("analysis", message) → AnalysisMessageHandler → WorkflowClient.start()
GET  /api/analysis/:id → request("report", message) → WorkflowResultHandler → stub.getResult() → reply
```

### Status
- [x] Model records (ReportRequest, MonthlyVolumes, ZoneFareStats, PeakHours, AnalyticalReport)
- [x] Activity interface + implementation (3 ClickHouse queries)
- [x] Workflow interface + implementation (fan-out/fan-in)
- [x] WorkflowVerticle (Temporal client, worker, EventBus consumers)
- [x] AppVerticle (POST trigger, GET retrieval)
- [x] AnalysisMessageHandler (async workflow start)
- [x] WorkflowResultHandler (blocking result retrieval via executeBlocking)
- [x] WorkflowStatusCheckerHandler (status check before workflow start, 409 if running)
- [x] Constants (shared workflow ID, field names)
- [x] Docker Compose (PostgreSQL, Temporal, ClickHouse, app)
- [x] Makefile (build, local, all targets)
- [x] Compilation verified
- [x] End-to-end tested — workflow executes, 3 activities run in parallel, report retrieved

### Deferred Decisions
- **Stage 2**: Anomaly detection activity (depends on Stage 1 results)
- **Stage 3**: Report aggregation
- **Child workflows vs activities-only**: Not decided
- **Report storage**: Currently Temporal history only. ClickHouse table later?

## Notes
- Do not assume — ask for clarification
- Do not add anything not explicitly requested
- Read `docs/memory.md` for session memory — ongoing plans, decisions, and session log.
