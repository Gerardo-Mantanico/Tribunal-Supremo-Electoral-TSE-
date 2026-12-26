#!/usr/bin/env bash
# Ejecuta compilación, pruebas y cobertura de todos los módulos, de dos en dos para no saturar el equipo.
set -uo pipefail
cd "$(dirname -- "${BASH_SOURCE[0]}")/.."
logs="$(mktemp -d)"
modulo() {
  if (cd "$1" && ./mvnw -q -B verify) > "$2/$1.log" 2>&1; then echo "OK     $1"
  else echo "FALLO  $1  ($2/$1.log)"; return 1; fi
}
export -f modulo
printf '%s\n' GT empadronamiento-service votacion-service notificaciones-service gateway eureka-server |
  xargs -P 2 -I{} bash -c 'modulo "$1" "$2"' _ {} "$logs"
