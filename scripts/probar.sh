#!/usr/bin/env bash
# Ejecuta la colección contra el sistema en marcha (perfil demo recién sembrado).
#   ./scripts/probar.sh                        todos los flujos en orden
#   ./scripts/probar.sh 04-seguridad.http      solo uno
set -euo pipefail
cd "$(dirname -- "${BASH_SOURCE[0]}")/.."
[[ -f .env ]] || { echo "Falta .env: ejecuta ./scripts/crear-env.sh" >&2; exit 1; }
valor() { grep -m1 "^$1=" .env | cut -d= -f2-; }

# Las credenciales de RabbitMQ quedan en el archivo privado (no versionado) que también usa el IDE.
umask 077
printf '{\n  "demo": {\n    "rabbitUser": "%s",\n    "rabbitPassword": "%s"\n  }\n}\n' \
  "$(valor RABBITMQ_USERNAME)" "$(valor RABBITMQ_PASSWORD)" > requests/http-client.private.env.json

[[ $# -gt 0 ]] || { cd requests; set -- 0*.http; cd ..; }
docker run --rm --network host --user "$(id -u):$(id -g)" -e HOME=/tmp -v "$PWD/requests":/workdir \
  jetbrains/intellij-http-client:latest -t 40000 \
  -v http-client.env.json -p http-client.private.env.json -e demo "$@"
