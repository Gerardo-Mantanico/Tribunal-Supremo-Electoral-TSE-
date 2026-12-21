#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd -- "$(dirname -- "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$ROOT_DIR"

if ! command -v docker >/dev/null 2>&1; then
  echo "Docker is required to reset the local demo stack." >&2
  exit 1
fi

if ! docker compose version >/dev/null 2>&1; then
  echo "Docker Compose is required to reset the local demo stack." >&2
  exit 1
fi

if ! command -v curl >/dev/null 2>&1; then
  echo "curl is required to verify that the local API starts after the reset." >&2
  exit 1
fi

echo "This will permanently delete the Compose volumes for this local stack:"
echo "  - PostgreSQL data, including any non-seed records"
echo "  - MinIO objects, including uploaded test files"
echo "Compose will then recreate the stack; only identity seeds are loaded."
echo "Do not run this against a shared or production environment."
read -r -p 'Type RESET LOCAL DEMO DATA to continue: ' confirmation

if [[ "$confirmation" != "RESET LOCAL DEMO DATA" ]]; then
  echo "Reset cancelled."
  exit 1
fi

docker compose down --volumes --remove-orphans
docker compose up --build --detach

api_url="http://localhost:${SERVER_PORT:-8080}/api/v1/v3/api-docs"
for _ in $(seq 1 60); do
  if curl --fail --silent --show-error "$api_url" >/dev/null 2>&1; then
    echo "Local demo stack is ready. Seed data has been reloaded."
    exit 0
  fi
  sleep 2
done

echo "The stack was recreated, but the API did not become ready in 120 seconds." >&2
echo "Inspect its startup logs with: docker compose logs app" >&2
exit 1
