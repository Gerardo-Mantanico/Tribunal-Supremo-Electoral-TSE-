#!/usr/bin/env bash
# Descarga el contrato OpenAPI de cada servicio en marcha (perfil demo) a docs/openapi/.
set -euo pipefail
cd "$(dirname -- "${BASH_SOURCE[0]}")/.."
exportar() {
  curl -fsS "http://127.0.0.1:$2/api/v1/v3/api-docs.yaml" -o "docs/openapi/$1.yaml"
  echo "docs/openapi/$1.yaml"
}
exportar monolito "${MONOLITO_PORT:-8081}"
exportar empadronamiento "${EMPADRONAMIENTO_PORT:-8082}"
exportar votacion "${VOTACION_PORT:-8083}"
exportar notificaciones "${NOTIFICACIONES_PORT:-8084}"
