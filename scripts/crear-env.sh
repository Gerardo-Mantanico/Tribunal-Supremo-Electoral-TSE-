#!/usr/bin/env bash
# Genera .env con secretos aleatorios. Si existe GT/.env (Proyecto 1), aprovecha sus credenciales de RENAP.
set -euo pipefail
cd "$(dirname -- "${BASH_SOURCE[0]}")/.."
[[ ! -e .env ]] || { echo ".env ya existe; bórralo tú si quieres regenerarlo." >&2; exit 1; }

umask 077
trap 'rm -f .env.nuevo' EXIT
while IFS= read -r linea; do
  case "$linea" in
    *PASSWORD= | JWT_SECRET= | SERVICE_JWT_SECRET=) printf '%s%s\n' "$linea" "$(openssl rand -hex 24)" ;;
    RENAP_CLIENT_ID= | RENAP_CLIENT_SECRET=)
      previa="$( [[ -f GT/.env ]] && grep -m1 "^$linea" GT/.env || true )"
      printf '%s\n' "${previa:-$linea}" ;;
    *) printf '%s\n' "$linea" ;;
  esac
done < .env.example > .env.nuevo
mv .env.nuevo .env
echo "Listo: .env creado (no se versiona)."
