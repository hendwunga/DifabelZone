#!/usr/bin/env bash
set -euo pipefail

# ============================================================
#  DifabelZone — Production Deploy Script
#  Run on the VPS to pull latest Docker image and restart.
#  GitHub Actions calls this via SSH (appleboy/ssh-action).
# ============================================================

APP_DIR="/opt/difabelzone"
COMPOSE_FILE="$APP_DIR/docker-compose.yml"
ENV_FILE="$APP_DIR/.env"

if [ ! -f "$COMPOSE_FILE" ]; then
  echo "ERROR: $COMPOSE_FILE not found. Run setup-vps.sh first."
  exit 1
fi

if [ ! -f "$ENV_FILE" ]; then
  echo "ERROR: $ENV_FILE not found. Create it first."
  exit 1
fi

cd "$APP_DIR"

echo "=== Pulling latest images ==="
docker compose -f "$COMPOSE_FILE" pull backend

echo "=== Restarting services ==="
docker compose -f "$COMPOSE_FILE" up -d --remove-orphans backend

echo "=== Health check ==="
for i in $(seq 1 30); do
  if curl -sf http://localhost:8088/api/v1/public/categories > /dev/null 2>&1; then
    echo "✅ Backend is healthy after ${i}s"
    exit 0
  fi
  sleep 2
done

echo "❌ Health check failed after 60s"
docker compose -f "$COMPOSE_FILE" logs --tail=50 backend
exit 1
