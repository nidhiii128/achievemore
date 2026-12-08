# AchieveMore

A small distributed system I built to understand how event-driven backends work in
practice. It's a task/collaboration service split into separate write and read
sides (CQRS), with an append-only event log as the source of truth (event
sourcing), Kafka between the services, and a live updates feed over Server-Sent
Events.

It isn't a production app. I built it to get hands-on with the patterns larger
backends actually use.

## What it does

You create tasks, assign them, and mark them complete through a write API. Each
action is stored as an event and published to Kafka. A separate read service
consumes those events and keeps query-friendly views (a task list and an activity
feed). A third service streams the same events to the browser over SSE, so the
dashboard updates live without a refresh.

## Architecture

![AchieveMore system architecture](docs/architecture.png)

### Detailed view (with the main classes in each service)

![AchieveMore detailed architecture](docs/architecture-detailed.png)

### How a change flows

1. The dashboard sends a change (create / assign / complete) to the command service.
2. The command service rebuilds the task's state from its events, checks the rules,
   and appends a new event to the event log in PostgreSQL.
3. It publishes the event to Kafka (topic `task-events`, keyed by `taskId` so events of
   one task stay in order) and replies `202 Accepted`.
4. The query service and the notification service both consume the event.
5. The query service updates the task list.
6. The notification service pushes a live update to every open browser over SSE.
7. The dashboard fetches the fresh task list from the query service.

A write returns `202 Accepted` as soon as the event is stored. The read side catches
up a moment later off the Kafka stream, so the system is eventually consistent. That's
the main trade-off: you give up read-your-own-write consistency in exchange for
services that scale and fail independently.

## The three services

**task-command-service** (port 8081) - the write side. Validates commands, appends
events to an event-store table, and publishes them to Kafka. State for a task is
rebuilt by replaying its events. A unique `(aggregate_id, sequence_no)` constraint
gives optimistic concurrency, so two conflicting writes can't both succeed — the
loser gets a `409`. Breaking a rule (like completing a task twice) returns `422`.

**task-query-service** (port 8082) - the read side. Consumes events and maintains the
task list and activity feed. No business rules here, just projections built for fast
reads.

**notification-service** (port 8083) - consumes events and pushes them to connected
browsers over SSE. Open connections live in a concurrent set; dead ones are dropped
when a send fails, so it doesn't leak connections.

The dashboard shows the server's reason when a command is rejected (`409`, `422`), and
after a live update it re-fetches the task list until it has caught up with the event.

## Tech

Java 21, Spring Boot 3.3, Apache Kafka, PostgreSQL, Docker and Docker Compose, GitHub
Actions for CI. The repo also includes a Bicep template for a planned Azure Container
Apps deployment (see Deployment below).

## Running it locally

You only need Docker installed.

```bash
docker compose up -d --build
```

That brings up Kafka, Postgres, the three services, and the dashboard. Once it's up:

- Dashboard: http://localhost:8099
- Health checks: http://localhost:8081/actuator/health (and 8082, 8083)
- Or run the end-to-end smoke test (needs `curl` and `jq`): `./scripts/demo.sh`

Stop it with `docker compose down` (data is kept in a Docker volume).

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

## Deployment

Right now the whole stack runs with Docker Compose. GitHub Actions builds and tests
all three services on every push.

Deploying to Azure is the next step. `infra/main.bicep` and the `deploy` job in
`.github/workflows/ci-cd.yml` describe an Azure Container Apps setup, but I haven't run
it yet. One piece it still needs is Event Hubs authentication (SASL_SSL), since the
services currently connect to Kafka without auth.

## Things I'd add next

- Deploy the stack to Azure.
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
├── infra/                      # Bicep template for Azure Container Apps (planned)
├── .github/workflows/          # CI pipeline
├── scripts/                    # run + demo helpers
└── docs/                       # architecture diagrams and notes
```

## Demo
<img width="1919" height="954" alt="Screenshot 2026-06-24 023207" src="https://github.com/user-attachments/assets/c0a90eb7-1ab3-46da-85a9-f9dfb58d683b" />
