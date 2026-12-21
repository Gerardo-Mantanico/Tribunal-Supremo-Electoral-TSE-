#!/usr/bin/env bash
# Entorno de prueba real (perfil prod, base vacía) para ejecutar las colecciones .http.
#   iniciar  borra SOLO los datos del proyecto tse-prueba y levanta todo desde cero
#   probar   ejecuta una colección (por defecto electoral-flow.http)
#   detener  apaga el entorno sin borrar los datos
set -euo pipefail
cd "$(dirname -- "${BASH_SOURCE[0]}")/.."

dc() { docker compose -p tse-prueba -f compose.yaml -f compose.prueba.yaml "$@"; }

case "${1:-}" in
  iniciar)
    [[ -f .env ]] || { echo "Falta GT/.env con las credenciales de RENAP (ver .env.example)." >&2; exit 1; }
    dc down --volumes
    dc up --build --detach
    for _ in $(seq 1 60); do
      if curl -fs http://localhost:8080/api/v1/v3/api-docs >/dev/null 2>&1; then
        echo "Listo:"
        echo "  API      http://localhost:8080/api/v1"
        echo "  Swagger  http://localhost:8080/api/v1/swagger-ui.html"
        echo "  Mailpit  http://localhost:8025"
        echo "  MinIO    http://localhost:9001"
        exit 0
      fi
      sleep 2
    done
    echo "La API no respondió en 120 segundos. Últimos logs:" >&2
    dc logs --tail 40 app >&2
    exit 1
    ;;
  probar)
    docker run --rm --network host -v "$PWD/requests":/workdir jetbrains/intellij-http-client \
      --no-progress -t 40000 -p http-client.private.env.json -e private "${2:-electoral-flow.http}"
    ;;
  detener)
    dc stop
    ;;
  *)
    echo "Uso: $0 {iniciar|probar [archivo.http]|detener}" >&2
    exit 2
    ;;
esac
