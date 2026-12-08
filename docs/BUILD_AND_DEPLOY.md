# Build & Run Guide

## Run locally

### Prerequisites
- **Docker Desktop**. It runs Kafka, PostgreSQL, the three services and the dashboard.
- Optional, only for building outside Docker: **JDK 21** and **Maven 3.9+**.

### Start everything
```bash
docker compose up -d --build
```
The first build downloads dependencies and takes a few minutes. Check that every
container is up:
```bash
docker compose ps
```
Then open the dashboard at **http://localhost:8099**.

### Try it from the command line
Create a task (returns `202 Accepted`):
```bash
curl -i -X POST http://localhost:8081/api/tasks \
  -H "Content-Type: application/json" \
  -d '{"title":"My task","createdBy":"nidhi"}'
```
A moment later it appears on the read side:
```bash
curl http://localhost:8082/api/tasks
```
That short delay is the eventual consistency between the write side and the read side.

### Look inside the database
```bash
docker exec -it achievemore-postgres-1 psql -U achieve -d achievemore
```
Useful queries:
```sql
SELECT aggregate_id, sequence_no, event_type FROM stored_events ORDER BY aggregate_id, sequence_no;
SELECT title, status, assignee FROM task_view;
```

### Stop
```bash
docker compose down        # stops containers, keeps data
docker compose down -v     # stops containers and deletes all data
```

### Build and test one service without Docker
```bash
cd services/task-command-service
mvn clean verify
```

### Troubleshooting
- **Services restart a few times at first boot:** they wait for the Kafka and
  PostgreSQL health checks. Give it a minute.
- **Port already in use:** change the left-hand port in `docker-compose.yml`
  (for example `"8099:80"` for the dashboard).

## CI

`.github/workflows/ci-cd.yml` builds and runs the tests for all three services on every
push and pull request to `main`.

## Azure (planned)

Deploying to Azure is the next step. `infra/main.bicep` is a draft template for
Azure Container Apps, and the `deploy` job in the workflow is written for it, but it has
not been run yet.
