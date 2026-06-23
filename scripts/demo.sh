#!/usr/bin/env bash
# End-to-end smoke test: create -> assign -> complete, then read the projections.
# Requires the stack to be up (docker compose up). Needs: curl, jq.
set -euo pipefail

CMD=http://localhost:8081
QRY=http://localhost:8082

echo "1) Create a task on the COMMAND service..."
TASK_ID=$(curl -s -X POST "$CMD/api/tasks" \
  -H "Content-Type: application/json" \
  -d '{"title":"Prepare Microsoft interview","description":"DSA + system design","createdBy":"nidhi"}' \
  | jq -r .taskId)
echo "   created taskId=$TASK_ID"

echo "2) Assign it..."
curl -s -X POST "$CMD/api/tasks/$TASK_ID/assign" \
  -H "Content-Type: application/json" -d '{"assignee":"nidhi"}' > /dev/null

echo "3) Complete it..."
curl -s -X POST "$CMD/api/tasks/$TASK_ID/complete" \
  -H "Content-Type: application/json" -d '{"completedBy":"nidhi"}' > /dev/null

echo "4) Wait for the read model to catch up (eventual consistency)..."
sleep 2

echo "5) Read the task back from the QUERY service:"
curl -s "$QRY/api/tasks/$TASK_ID" | jq .

echo "6) Activity feed:"
curl -s "$QRY/api/activity?limit=5" | jq .
