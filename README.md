# AchieveMore — Event-Driven Task Platform

> An event-sourced, CQRS-based task & collaboration backend that fans out updates
> in real time. Built to mirror the kind of distributed, productivity-focused
> systems behind Microsoft 365 / Teams / Planner — *empowering teams to achieve more.*

[![CI-CD](https://img.shields.io/badge/CI--CD-GitHub_Actions-blue)]()
[![Java](https://img.shields.io/badge/Java-21-orange)]()
[![Spring Boot](https://img.shields.io/badge/Spring_Boot-3.3-green)]()
[![Azure](https://img.shields.io/badge/Cloud-Azure_Container_Apps-0078D4)]()

---

## Why this project exists

Most student projects are a single CRUD app. This one deliberately demonstrates the
patterns real backend teams use at scale:

- **CQRS** — separate services for writes (commands) and reads (queries).
- **Event Sourcing** — the source of truth is an append-only log of events, not a
  mutable row. State is rebuilt by replaying events.
- **Event-driven microservices** — services communicate asynchronously through Kafka,
  not direct calls, so they scale and fail independently.
- **Real-time fan-out** — a notification service pushes live updates to browsers over SSE.
- **Cloud-native delivery** — containerized, deployed to Azure Container Apps via
  Infrastructure as Code (Bicep) and a GitHub Actions CI/CD pipeline.

## Architecture at a glance

```
                       ┌──────────────────────────┐
   HTTP (commands)     │   task-command-service   │   write side (CQRS)
  ───────────────────► │   • Jakarta validation   │
                       │   • Event store (Postgres)│  append-only events
                       │   • Optimistic concurrency│
                       └────────────┬─────────────┘
                                    │ publishes domain events
                                    ▼
                         ┌─────────────────────┐
                         │       Kafka         │   "task-events" topic
                         │  (Azure Event Hubs) │   keyed by taskId → ordered
                         └─────┬──────────┬────┘
            consumes events    │          │   consumes events
                               ▼          ▼
        ┌────────────────────────┐   ┌──────────────────────────┐
        │   task-query-service   │   │   notification-service   │
        │  • read projections    │   │  • SSE fan-out           │
        │  • task list + activity│   │  • concurrent subscriber │
        │    feed (Postgres)     │   │    registry              │
        └───────────┬────────────┘   └────────────┬─────────────┘
         HTTP (queries)                  Server-Sent Events
         ◄───────────                    ◄─────────── browsers
```

A write returns **202 Accepted** the moment the event is durably stored. Read models
and notifications update **asynchronously** — the system is *eventually consistent*,
which is the honest trade-off CQRS makes for scalability.

## Tech stack

| Layer            | Technology                                              |
|------------------|---------------------------------------------------------|
| Language         | Java 21                                                 |
| Framework        | Spring Boot 3.3 (Web, Data JPA, Validation, Kafka)      |
| Event broker     | Apache Kafka (local) / Azure Event Hubs (cloud)         |
| Storage          | PostgreSQL (event store + read projections)             |
| Real-time        | Server-Sent Events (SSE)                                |
| Containerization | Docker, Docker Compose, multi-stage builds              |
| Cloud            | Azure Container Apps, Azure Container Registry          |
| IaC              | Bicep                                                   |
| CI/CD            | GitHub Actions                                          |

## Repository layout

```
achievemore/
├── docker-compose.yml              # one-command local stack
├── services/
│   ├── task-command-service/       # CQRS write side + event sourcing
│   ├── task-query-service/         # CQRS read side (projections)
│   └── notification-service/       # real-time SSE fan-out
├── infra/
│   ├── main.bicep                  # all Azure resources
│   └── main.parameters.json
├── .github/workflows/ci-cd.yml     # build, test, push, deploy
├── scripts/
│   ├── run-local.sh                # docker compose up wrapper
│   └── demo.sh                     # end-to-end smoke test
└── docs/
    ├── ARCHITECTURE.md             # design decisions & trade-offs
    └── BUILD_AND_DEPLOY.md         # step-by-step local + Azure guide
```

## Quick start (local)

Prerequisites: Docker Desktop. (Maven/JDK only needed if you build outside Docker.)

```bash
git clone <your-repo-url> achievemore && cd achievemore
./scripts/run-local.sh          # builds & starts Kafka, Postgres, 3 services
```

Then, in another terminal, run the end-to-end demo (needs curl + jq):

```bash
./scripts/demo.sh
```

You'll watch a task get created on the command service, then appear — a moment later —
on the query service, proving the asynchronous CQRS flow end to end.

## API reference

**Command service** (`http://localhost:8081`)

| Method | Path                          | Body                                  |
|--------|-------------------------------|---------------------------------------|
| POST   | `/api/tasks`                  | `{title, description, createdBy}`     |
| POST   | `/api/tasks/{id}/assign`      | `{assignee}`                          |
| POST   | `/api/tasks/{id}/complete`    | `{completedBy}`                       |

**Query service** (`http://localhost:8082`)

| Method | Path                                  | Notes                          |
|--------|---------------------------------------|--------------------------------|
| GET    | `/api/tasks`                          | `?assignee=` or `?status=`     |
| GET    | `/api/tasks/{id}`                     | single task view               |
| GET    | `/api/activity?limit=20`              | chronological activity feed    |

**Notification service** (`http://localhost:8083`)

| Method | Path                          | Notes                              |
|--------|-------------------------------|------------------------------------|
| GET    | `/api/notifications/stream`   | SSE stream (`text/event-stream`)   |
| GET    | `/api/notifications/stats`    | active connections + delivered     |

Subscribe to live updates from a browser console:

```js
const es = new EventSource("http://localhost:8083/api/notifications/stream");
es.addEventListener("task-notification", e => console.log(JSON.parse(e.data)));
```

## Deploy to Azure

See **[docs/BUILD_AND_DEPLOY.md](docs/BUILD_AND_DEPLOY.md)** for the full walkthrough.
The short version:

```bash
az group create -n achievemore-rg -l centralindia
az deployment group create -g achievemore-rg -f infra/main.bicep \
  -p namePrefix=achievemore pgAdminPassword='<StrongPassw0rd!>'
```

Everything fits inside the **Azure for Students** free credit. Remember to
`az group delete -n achievemore-rg` when you're done to avoid charges.

## What I learned / can talk about in interviews

See **[docs/ARCHITECTURE.md](docs/ARCHITECTURE.md)** for the design rationale,
trade-offs, and the questions an interviewer is likely to ask about this system.

---

*Built by Nidhi Bhawari.*
