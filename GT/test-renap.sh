#!/usr/bin/env bash

set -euo pipefail

if [[ ! -f .env ]]; then
  printf 'No existe GT/.env. Copia .env.example y configura las credenciales.\n' >&2
  exit 1
fi

set -a
source .env
set +a

: "${RENAP_CLIENT_ID:?Falta RENAP_CLIENT_ID en .env}"
: "${RENAP_CLIENT_SECRET:?Falta RENAP_CLIENT_SECRET en .env}"
: "${RENAP_TOKEN_URL:?Falta RENAP_TOKEN_URL en .env}"
: "${RENAP_BASE_URL:?Falta RENAP_BASE_URL en .env}"

cui="${1:-2456789010901}"

printf 'Solicitando token a RENAP...\n'
token_response=$(curl -sS \
  -u "$RENAP_CLIENT_ID:$RENAP_CLIENT_SECRET" \
  -H 'Content-Type: application/x-www-form-urlencoded' \
  --data-urlencode 'grant_type=client_credentials' \
  --data-urlencode "scope=${RENAP_SCOPE:-territories:read citizens:read}" \
  "$RENAP_TOKEN_URL")

token=$(printf '%s' "$token_response" | tr ',' '\n' \
  | awk -F'"' '$2 == "access_token" {print $4}')

if [[ -z "$token" ]]; then
  printf 'RENAP no devolvió un access_token.\n%s\n' "$token_response" >&2
  exit 1
fi

if [[ "${1:-}" == "--citizens" ]]; then
  search_body='{"page":0,"pageSize":20}'
  if [[ -n "${2:-}" ]]; then
    search_body=$(printf '{"page":0,"pageSize":20,"cui":"%s"}' "$2")
  fi

  printf 'Consultando /citizens con QUERY...\n'
  curl -sS \
    -X QUERY \
    -w '\nHTTP_STATUS:%{http_code}\n' \
    -H "Authorization: Bearer $token" \
    -H 'Content-Type: application/json' \
    -d "$search_body" \
    "$RENAP_BASE_URL/citizens"
  exit 0
fi

printf 'Consultando /citizens/%s...\n' "$cui"
curl -sS \
  -w '\nHTTP_STATUS:%{http_code}\n' \
  -H "Authorization: Bearer $token" \
  "$RENAP_BASE_URL/citizens/$cui"
