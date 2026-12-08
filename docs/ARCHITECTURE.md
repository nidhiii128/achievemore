# Architecture & Design Decisions

This document explains *why* AchieveMore is built the way it is. Each section is a
decision, the reasoning, and the trade-off accepted.

![AchieveMore system architecture](architecture-detailed.png)

## 1. Why CQRS (separate command and query services)?

**Decision.** Writes go to `task-command-service`; reads come from
`task-query-service`. They share nothing but the event stream on Kafka.

**Why.** Reads and writes have opposite needs. Writes must enforce invariants and
stay consistent; reads must be fast and are often shaped very differently from the
write model (e.g. an "activity feed" is awkward to produce from a normalized tasks
table). Splitting them lets each side scale and evolve on its own — you can add a
new read projection without touching write logic at all.

**Trade-off.** The system becomes **eventually consistent**: just after a write,
the read side may be a few hundred milliseconds behind. We embrace this by returning
`202 Accepted` from commands instead of `200 OK`, signalling "accepted, will be
reflected shortly."

> This is the same pattern I worked with on Apache Fineract during GSoC, where
> commands run through a typed CQRS-style command framework. AchieveMore is my own
> from-scratch implementation of that idea.

## 2. Why event sourcing instead of storing current state?

**Decision.** The command service never stores "the task as it is now." It stores an
append-only log of **events** (`TaskCreated`, `TaskAssigned`, `TaskCompleted`) and
rebuilds current state by replaying them (`TaskAggregate.replay`).

**Why.**
- **Full audit trail** for free — every change is a first-class, timestamped fact.
  Invaluable in a productivity/collaboration product ("who changed what, when").
- **Temporal queries** — you can reconstruct the state of a task at any past moment.
- It's the natural source of the event stream other services consume.

**Trade-off.** More moving parts than a CRUD table, and replaying long histories has
a cost. In a production system you'd add **snapshots** (periodically persist a rolled-up
state so replay starts from the latest snapshot). Called out here as a known next step.

## 3. How is concurrency handled on writes?

Two writers acting on the same task could corrupt its history. The event store uses
**optimistic concurrency**: a `UNIQUE(aggregate_id, sequence_no)` constraint. Each
append targets `expectedVersion + 1`; if another writer already took that sequence
number, the insert violates the constraint and we translate it into a
`409 Conflict` (`ConcurrencyException`) rather than silently clobbering data. No
locks, no blocking — it scales well under contention.

## 4. Why Kafka, and why key by task id?

Services must not call each other synchronously (that recreates a distributed
monolith). Kafka decouples them: the command service publishes, and any number of
consumers (query, notification, future analytics) subscribe independently.

Messages are **keyed by `taskId`** so all events for one task land on the same
partition and are therefore processed **in order**. Ordering matters: `Assigned`
must be applied before `Completed`.

## 5. The real-time notification design (concurrency focus)

`notification-service` keeps a `SubscriberRegistry` of open SSE connections in a
`ConcurrentHashMap.newKeySet()`. This is a genuine concurrency problem:

- **Many web threads** register/deregister emitters as browsers connect and disconnect.
- **One Kafka consumer thread** iterates the set and broadcasts each event.

A concurrent set lets both proceed without explicit locks. Dead connections (closed
tabs, dropped networks) are detected on `send()` failure and removed on the spot, so
the registry **self-heals** and never leaks emitters. This directly exercises the
multi-threading and concurrency skills from my coursework and my raw-sockets chat
server project.

## 6. Observability & operations

Every service exposes Spring Boot Actuator health/metrics endpoints
(`/actuator/health`). Docker Compose uses health checks so the services start only
after Kafka and PostgreSQL are ready. Images are built in multi-stage Dockerfiles and
run as a non-root user. Deploying to Azure is planned; `infra/main.bicep` is a draft
template for Azure Container Apps.

## Common questions

- **"What happens if the query service is down when an event is published?"**
  Nothing is lost — Kafka retains the event; the consumer resumes from its committed
  offset when it restarts (`auto-offset-reset: earliest` on first run).
- **"How do you prevent double-processing?"** Kafka delivers at least once, so an event
  can arrive twice. The task list is safe (it is keyed by `taskId`), but the activity
  feed would get a duplicate line. The fix is to track the last processed sequence
  number per task and skip events already applied.
- **"How would you scale the write side?"** Partition the event store by aggregate and
  add command-service replicas; optimistic concurrency keeps correctness intact.
- **"Why eventual consistency is acceptable here?"** A task appearing in a list a few
  hundred ms later is fine for a collaboration tool; we trade strict consistency for
  availability and scale (a deliberate CAP-theorem choice).
