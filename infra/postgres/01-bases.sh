#!/usr/bin/env bash
# Una base y un usuario por servicio. Sin CONNECT público, las credenciales de uno no abren la base de otro.
set -euo pipefail

crear() {
  local servicio="$1" clave="$2"
  psql -v ON_ERROR_STOP=1 --username "$POSTGRES_USER" -v nombre="$servicio" -v clave="$clave" <<'SQL'
CREATE ROLE :"nombre" LOGIN PASSWORD :'clave';
CREATE DATABASE :"nombre" OWNER :"nombre";
REVOKE CONNECT, TEMPORARY ON DATABASE :"nombre" FROM PUBLIC;
SQL
}

crear monolito "$MONOLITO_DB_PASSWORD"
crear empadronamiento "$EMPADRONAMIENTO_DB_PASSWORD"
crear votacion "$VOTACION_DB_PASSWORD"
crear notificaciones "$NOTIFICACIONES_DB_PASSWORD"
