#!/usr/bin/env bash
# Construye o publica las imágenes versionadas de todos los servicios.
#   ./scripts/imagenes.sh construir 2.0.0
#   ./scripts/imagenes.sh publicar  2.0.0   (requiere `docker login`; las hace públicas)
set -euo pipefail
cd "$(dirname -- "${BASH_SOURCE[0]}")/.."
SERVICIOS=(eureka gateway monolito empadronamiento votacion notificaciones)
[[ $# -eq 2 ]] || { sed -n '2,4p' "$0" >&2; exit 2; }
export VERSION="$2" REVISION
REVISION="$(git rev-parse --short HEAD)"
case "$1" in
  construir) docker compose build "${SERVICIOS[@]}" ;;
  publicar) docker compose push "${SERVICIOS[@]}" ;;
  *) echo "Acción desconocida: $1" >&2; exit 2 ;;
esac
