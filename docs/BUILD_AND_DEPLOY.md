# Build & Deploy Guide

A step-by-step path from "fresh clone" to "running on Azure." Written so you can
follow it even if it's your first cloud deployment.

---

## Part A — Run locally (15 minutes)

### Prerequisites
- **Docker Desktop** (the only hard requirement — it runs Kafka, Postgres, and all
  three services).
- Optional for development outside Docker: **JDK 21** and **Maven 3.9+**.
- For the demo script: **curl** and **jq**.

### Steps
1. Clone and enter the repo:
   ```bash
   git clone <your-repo-url> achievemore && cd achievemore
   ```
2. Start everything:
   ```bash
   ./scripts/run-local.sh
   # (equivalent to: cp .env.example .env && docker compose up --build)
   ```
   First build downloads dependencies and may take a few minutes. Wait until all three
   services log "Started ...Application".
3. In a second terminal, run the end-to-end demo:
   ```bash
   ./scripts/demo.sh
   ```
   Expected: a task is created on :8081, and a moment later the same task and its
   activity feed are returned from :8082. That lag *is* CQRS eventual consistency.

### Build/test a single service without Docker
```bash
cd services/task-command-service
mvn clean verify        # compiles + runs unit tests
```

### Troubleshooting
- **Services restart in a loop at first boot** — they're waiting on Kafka/Postgres
  health checks. Compose retries automatically; give it a minute.
- **Port already in use** — stop whatever owns 8081/8082/8083/5432/9092, or edit the
  port mappings in `docker-compose.yml`.

---

## Part B — Deploy to Azure (free tier)

> Use an **Azure for Students** subscription (free credit, no card). Pick the region
> **centralindia** or **southindia** for lowest latency from India.

### 1. Install & sign in
```bash
# Install the Azure CLI, then:
az login
az account show          # confirm the right subscription is active
```

### 2. Create a resource group
```bash
az group create -n achievemore-rg -l centralindia
```

### 3. Deploy all infrastructure with Bicep
```bash
az deployment group create \
  -g achievemore-rg \
  -f infra/main.bicep \
  -p namePrefix=achievemore pgAdminPassword='Choose-A-Strong-Passw0rd!'
```
This provisions ACR, the Container Apps environment, PostgreSQL, Event Hubs (Kafka),
and the three apps. The command prints the public URLs as outputs.

### 4. Build & push the images, then redeploy
The first deploy references `:latest` images that don't exist yet. Build them straight
into ACR (no local Docker needed):
```bash
ACR=$(az acr list -g achievemore-rg --query "[0].name" -o tsv)
for svc in task-command-service task-query-service notification-service; do
  az acr build --registry $ACR --image $svc:latest ./services/$svc
done
# re-run step 3 so Container Apps pick up the freshly pushed images
```

### 5. Verify
```bash
az containerapp list -g achievemore-rg \
  --query "[].{name:name, url:properties.configuration.ingress.fqdn}" -o table
```
Hit `https://<command-fqdn>/actuator/health` — you should see `{"status":"UP"}`.

### 6. Tear down (important — avoids charges)
```bash
az group delete -n achievemore-rg --yes --no-wait
```

---

## Part C — Wire up CI/CD (optional but impressive)

`.github/workflows/ci-cd.yml` builds and tests every push, and on `main` it builds
images and deploys. To enable the deploy job, add two GitHub repository secrets:

1. **`AZURE_CREDENTIALS`** — a service principal with access to the resource group:
   ```bash
   az ad sp create-for-rbac --name achievemore-ci \
     --role contributor \
     --scopes /subscriptions/<sub-id>/resourceGroups/achievemore-rg \
     --sdk-auth
   ```
   Paste the whole JSON output as the secret value.
2. **`PG_ADMIN_PASSWORD`** — the same PostgreSQL password you used in Part B.

Also set `ACR_NAME` in the workflow `env:` block to your actual ACR name (from step 4).

Now every merge to `main` ships automatically. That's a complete, production-shaped
delivery pipeline — a strong thing to point to in an interview.
