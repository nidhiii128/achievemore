# AchieveMore

A small distributed system I built to understand how event-driven backends work in
practice. It's a task/collaboration service split into separate write and read
sides (CQRS), with an append-only event log as the source of truth (event
sourcing), Kafka between the services, and a live updates feed over Server-Sent
Events.

It isn't a production app. I built it to get hands-on with the patterns larger
backends actually use, and to have something concrete to walk through in interviews.

## What it does

You create tasks, assign them, and mark them complete through a write API. Each
action is stored as an event and published to Kafka. A separate read service
consumes those events and keeps query-friendly views (a task list and an activity
feed). A third service streams the same events to the browser over SSE, so the
dashboard updates live without a refresh.

## Architecture

```
                       ┌ ────────────────────────── ┐
   HTTP (commands)     │   task-command-service     │   write side (CQRS)
  ───────────────────► │   • Jakarta validation     │
                       │   • Event store (Postgres) │  append-only events
                       │   • Optimistic concurrency │
                       └ ────────────┬───────────── ┘
                                    │ publishes events
                                    ▼
                         ┌─────────────────────┐
                         │     Apache Kafka    │   "task-events" topic
                         │                     │   keyed by taskId → ordered
                         └─────┬──────────┬────┘
            consumes events    │          │   consumes events
                               ▼          ▼
        ┌────────────────────────┐   ┌──────────────────────────┐
        │   task-query-service   │   │   notification-service   │
        │  read projections:     │   │  SSE fan-out to browsers │
        │  task list + activity  │   │  (concurrent subscriber  │
        │  feed (Postgres)       │   │   registry)              │
        └───────────┬────────────┘   └────────────┬─────────────┘
         HTTP (queries)                  Server-Sent Events
         ◄───────────                    ◄─────────── browsers
```

A write returns `202 Accepted` as soon as the event is stored. The read side catches
up a moment later off the Kafka stream, so the system is eventually consistent. That's
the main trade-off: you give up read-your-own-write consistency in exchange for
services that scale and fail independently.

## The three services

**task-command-service** (port 8081) - the write side. Validates commands, appends
events to an event-store table, and publishes them to Kafka. State for a task is
rebuilt by replaying its events. A unique `(aggregate_id, sequence_no)` constraint
gives optimistic concurrency, so two conflicting writes can't both succeed — the
loser gets a `409`.

**task-query-service** (port 8082) - the read side. Consumes events and maintains the
task list and activity feed. No business rules here, just projections built for fast
reads.

**notification-service** (port 8083) - consumes events and pushes them to connected
browsers over SSE. Open connections live in a concurrent set; dead ones are dropped
when a send fails, so it doesn't leak connections.

## Tech

Java 21, Spring Boot 3.3, Apache Kafka, PostgreSQL, Docker and Docker Compose. The
repo also includes a Bicep template and a GitHub Actions workflow for an Azure
Container Apps deployment (see Deployment below).

## Running it locally

You only need Docker installed.

```bash
docker compose up --build
```

That brings up Kafka, Postgres, the three services, and the dashboard. Once it's up:

- Dashboard: http://localhost:8080
- Health checks: http://localhost:8081/actuator/health (and 8082, 8083)
- Or run the end-to-end smoke test (needs `curl` and `jq`): `./scripts/demo.sh`

The smoke test creates a task on the command service and then reads it back from the
query service a moment later, which shows the async CQRS flow working end to end.

## API

Command service (8081):

| Method | Path                       | Body                              |
|--------|----------------------------|-----------------------------------|
| POST   | `/api/tasks`               | `{title, description, createdBy}` |
| POST   | `/api/tasks/{id}/assign`   | `{assignee}`                      |
| POST   | `/api/tasks/{id}/complete` | `{completedBy}`                   |

Query service (8082):

| Method | Path                       | Notes                            |
|--------|----------------------------|----------------------------------|
| GET    | `/api/tasks`               | optional `?assignee=` `?status=` |
| GET    | `/api/tasks/{id}`          | one task                         |
| GET    | `/api/activity?limit=20`   | activity feed                    |

Notification service (8083):

| Method | Path                        | Notes                    |
|--------|-----------------------------|--------------------------|
| GET    | `/api/notifications/stream` | SSE stream               |
| GET    | `/api/notifications/stats`  | active connections count |

Subscribing from the browser:

```js
const es = new EventSource("http://localhost:8083/api/notifications/stream");
es.addEventListener("task-notification", e => console.log(JSON.parse(e.data)));
```

## Deployment

I deployed this on an Azure VM running the same Docker Compose stack. The steps I
followed are in `docs/DEPLOY_AZURE_VM.md`.

The repo also includes `infra/main.bicep` and `.github/workflows/ci-cd.yml` for a more
cloud-native setup on Azure Container Apps (managed Postgres, Event Hubs as a
Kafka-compatible broker, autoscaling). That path needs the Event Hubs SASL auth wired
into the services, which I've noted as a next step rather than something I've run.

## Things I'd add next

- Snapshots so rebuilding an aggregate doesn't replay its entire event history.
- Idempotent consumers keyed on sequence number, plus a dead-letter topic.
- Integration tests with Testcontainers spinning up real Kafka and Postgres.

## Repo layout

```
achievemore/
├── docker-compose.yml          # local stack: Kafka, Postgres, services, dashboard
├── services/
│   ├── task-command-service/   # write side + event sourcing
│   ├── task-query-service/     # read projections
│   └── notification-service/   # SSE fan-out
├── frontend/                   # single-page dashboard
├── infra/                      # Bicep template for Azure Container Apps
├── .github/workflows/          # CI/CD pipeline
├── scripts/                    # run + demo helpers
└── docs/                       # architecture and deployment notes
```
## Demo
<img width="1919" height="954" alt="Screenshot 2026-06-24 023207" src="https://github.com/user-attachments/assets/c0a90eb7-1ab3-46da-85a9-f9dfb58d683b" />
