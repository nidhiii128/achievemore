# Build & deploy

How to run AchieveMore locally, and notes on how I deployed it to Azure.

## Run it locally

The only thing you need installed is Docker. JDK 21 and Maven are optional, and only
if you want to build a service outside Docker.

```bash
docker compose up --build
```

This starts Kafka, Postgres, the three services, and the dashboard. The first build
pulls dependencies and compiles everything, so give it a few minutes. It's ready when
the three services log `Started ...Application`.

Once it's up:

- Dashboard: http://localhost:8080
- Health: http://localhost:8081/actuator/health (also 8082, 8083)
- Smoke test (needs `curl` and `jq`): `./scripts/demo.sh`

The smoke test creates a task on the command service and reads it back from the query
service a moment later. The small delay between the two is the eventual consistency
you'd expect from CQRS.

### Building one service on its own

```bash
cd services/task-command-service
mvn clean verify        # compile + run the unit tests
```

### If something doesn't come up

- The services may restart a couple of times on first boot while they wait for Kafka
  and Postgres to pass their health checks. Compose retries automatically.
- If a port is already taken (8080–8083, 5432, 9092), stop whatever is using it or
  change the mapping in `docker-compose.yml`.

## Deploying to Azure

I deployed this on a single Azure VM running the same Docker Compose stack. It's the
simplest reliable option, it needed no code changes, and it stays inside the Azure for
Students credit. The full walkthrough is in `DEPLOY_AZURE_VM.md`; the short version:

1. `az login --use-device-code`, then create a resource group.
2. `az vm create` an Ubuntu VM (I used `Standard_B2as_v2`), and `az vm open-port` for
   8080–8083.
3. Copy the project across with `scp`, SSH in, install Docker, and run
   `sudo docker compose up -d --build`.
4. Open `http://<vm-public-ip>:8080`.
5. When you're done, `az group delete --name achievemore-rg --yes` so it stops using
   credit.

## The Container Apps option (not yet run)

`infra/main.bicep` and `.github/workflows/ci-cd.yml` describe a more cloud-native
setup: Azure Container Apps for the services, managed PostgreSQL, and Event Hubs as a
Kafka-compatible broker, with images built into a container registry and deployed by
GitHub Actions.

I haven't run this end to end. The one piece it still needs is Event Hubs
authentication: the services currently connect to Kafka with no auth (fine locally and
on the VM), but Event Hubs requires SASL_SSL. Wiring that in — passing the Event Hubs
connection string into the services as `spring.kafka.properties.*` — is the remaining
step before this path works. I'm keeping it in the repo as the intended next iteration.
