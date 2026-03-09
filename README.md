# NYC Taxi Analytical Report

## Use Case
Run analytical queries over NYC Yellow Taxi trip data in ClickHouse, orchestrated as a Temporal workflow. Three independent metrics are computed in parallel (fan-out), results are collected (fan-in), and the final report is stored by Temporal for later retrieval.

## Tech Stack

- Java 25 with Vert.x 5.0.8 (event-driven, non-blocking)
- Temporal SDK 1.33.0 for workflow orchestration
- ClickHouse JDBC 0.9.6 for analytical queries
- Maven build system, Docker Compose for infrastructure

## What It Does

1. `POST /api/analysis` triggers an `AnalyticalReportWorkflow` on Temporal
2. The workflow fans out 3 independent activities in parallel:
   - `computeMonthlyVolumes` — trips and revenue by month
   - `computeZoneFareStats` — trips, average fare, average distance by pickup zone
   - `computePeakHours` — trips by hour and day of week
3. All 3 activities run ClickHouse SQL queries via JDBC
4. `Promise.allOf()` waits for all to complete, assembles `AnalyticalReport`
5. `GET /api/analysis/:workflowId` retrieves the completed report from Temporal

## Prerequisites

- Data must already be loaded into ClickHouse `yellow_tripdata` table (see [temporal-spring-boot](../temporal-spring-boot) for ingestion)
- Build the application image: `make local`

## API

### Trigger Analysis

`POST /api/analysis`

```bash
curl -X POST http://localhost:8080/api/analysis \
  -H "Content-Type: application/json" \
  -d '{"startDate":"2024-01-01","endDate":"2024-04-01"}'
```

Returns `202 Acknowledged`. The workflow runs asynchronously. Returns `409` if a workflow is already running.

### Retrieve Report

`GET /api/analysis/:workflowId`

```bash
curl http://localhost:8080/api/analysis/taxi-data-analysis
```

Returns the `AnalyticalReport` JSON. Returns 500 if the workflow is still running or the ID doesn't exist.

## Docker Compose

### Start All Services

```bash
docker compose up -d
```

| Service | Port | Description |
|---|---|---|
| postgresql | 5432 | Temporal persistence |
| temporal | 7233 | Temporal server |
| temporal-ui | 8088 | Temporal web dashboard |
| clickhouse | 8123, 9000 | ClickHouse (HTTP and native) |
| clickhouse-init | — | Creates table on startup |
| taxi-app | 8080 | Application |

## Build

```bash
make build    # Maven clean package
make local    # Build image to local Docker daemon
make          # Build multi-platform image and push to registry
```
