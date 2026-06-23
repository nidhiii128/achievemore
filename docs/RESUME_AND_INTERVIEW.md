# Resume Bullets & Microsoft-Fit Notes

How to present this project on your resume and in interviews, mapped to the
Microsoft Software Engineering Intern JD.

## Resume bullets (pick 2–3)

**Primary (lead with this one):**
> Built **AchieveMore**, an event-driven task platform using **Java 21, Spring Boot,
> Apache Kafka, and CQRS with event sourcing**, deployed to **Azure Container Apps**
> via **Bicep IaC** and a **GitHub Actions** CI/CD pipeline.

**Concurrency / systems angle:**
> Designed a real-time notification service that fans out events to browsers over
> **Server-Sent Events**, using a lock-free **concurrent subscriber registry** that
> self-heals dropped connections under load.

**Correctness angle:**
> Implemented an append-only **event store** with **optimistic concurrency control**
> (unique aggregate-sequence constraint), rebuilding aggregate state by replaying
> events and rejecting stale writes with HTTP 409.

## How it maps to the Microsoft JD

| JD line | What this project shows |
|---|---|
| "object-oriented language, 1 year" | Java 21 throughout, idiomatic OOP + records + sealed types |
| "data structures and algorithms" | concurrent collections, partitioned ordering, event replay |
| "apply engineering principles to complex problems" | CQRS, event sourcing, eventual consistency trade-offs |
| "availability, reliability, observability, performance" | Actuator health/metrics, Log Analytics, autoscaling, retries |
| top skills: Architecture, Automation, Kafka | microservice architecture, IaC automation, Kafka broker |
| Microsoft mission ("achieve more") | a productivity/collaboration platform by design |

The four gaps from the resume review are now all covered: **cloud (Azure)**, a
**message broker (Kafka)**, **IaC/automation (Bicep + GitHub Actions)**, and a
**real deployment story**.

## 60-second verbal pitch

> "I built an event-driven task platform modeled on the kind of collaboration backend
> behind tools like Teams or Planner. It's split into command and query services
> following CQRS — the write side is event-sourced, so the source of truth is an
> append-only log of events, and I rebuild state by replaying them. The services talk
> over Kafka rather than calling each other directly, keyed by task id so events stay
> ordered. A third service streams live updates to browsers over SSE using a
> concurrent subscriber registry. It's containerized and deployed to Azure Container
> Apps with Bicep and a GitHub Actions pipeline. The interesting trade-off was
> embracing eventual consistency to get scalability — commands return 202, and read
> models catch up asynchronously."

## Honesty note

Don't claim it serves production traffic. Frame it as a **learning project that
implements production patterns**. If asked "what would you add next?": snapshots for
faster replay, idempotent consumers keyed on sequence number, a dead-letter topic,
and end-to-end integration tests with Testcontainers. Knowing the *limitations*
impresses interviewers more than overclaiming.
