#!/usr/bin/env bash
# Convenience wrapper to start the whole stack locally.
set -euo pipefail
cd "$(dirname "$0")/.."
[ -f .env ] || cp .env.example .env
echo "Building and starting AchieveMore (Kafka + Postgres + 3 services)..."
docker compose up --build
