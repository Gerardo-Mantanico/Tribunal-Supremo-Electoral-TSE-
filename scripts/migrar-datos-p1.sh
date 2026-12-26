#!/usr/bin/env bash
# Reparte una base del Proyecto 1 entre los servicios.
#
#   1. Restaurar el respaldo del P1 en la base `monolito` (vacía):
#        pg_dump --no-owner --no-acl <base P1> > p1.sql
#        docker compose up --detach --wait postgres
#        docker compose exec -T postgres psql -U monolito -d monolito -v ON_ERROR_STOP=1 -q < p1.sql
#   2. Arrancar todo con PERFIL=prod: cada servicio crea su esquema y el monolito conserva lo suyo.
#   3. Ejecutar este script. Se niega a escribir en un servicio que ya tenga datos y deja la base de origen intacta.
#
# Cada servicio se carga en una transacción: o entra completo o no entra.
set -euo pipefail
cd "$(dirname -- "${BASH_SOURCE[0]}")/.."

en() { docker compose exec -T postgres psql -U postgres -v ON_ERROR_STOP=1 -qAt -d "$1" "${@:2}"; }

# exigir_vacia <base> <tabla>
exigir_vacia() {
  [[ "$(en "$1" -c "select count(*) from $2")" == 0 ]] || { echo "$1 ya tiene datos en $2: no se toca." >&2; exit 1; }
}

# cargar <base de destino> <tabla> <columnas> <consulta en la base de origen>
cargar() {
  printf 'copy %s (%s) from stdin;\n' "$2" "$3"
  en monolito -c "copy ($4) to stdout"
  printf '\\.\n'
}

exigir_vacia empadronamiento registration.voter_registration
exigir_vacia votacion voting.participation
exigir_vacia votacion replica.election
exigir_vacia notificaciones notifications.notification

VISIBLES="state <> 'CONFIGURACION'"
trabajo="$(mktemp -d)"
trap 'rm -rf "$trabajo"' EXIT

{
  echo 'begin;'
  cargar empadronamiento registration.election id,code,name,registration_deadline,voting_start,voting_end \
    "select id, code, name, registration_deadline, voting_start, voting_end from elections.election where $VISIBLES"
  cargar empadronamiento registration.voter_registration \
    id,election_id,citizen_cui,table_id,table_code,center_id,center_code,department_code,municipality_code,enabled_at_registration,registered_at \
    "select r.id, r.election_id, r.citizen_cui, r.table_id, s.table_code, r.center_id, s.center_code, r.department_code, r.municipality_code, r.enabled_at_registration, r.registered_at from registration.voter_registration r join registration.table_slot s on s.table_id = r.table_id"
  echo 'commit;'
} > "$trabajo/empadronamiento.sql"

{
  echo 'begin;'
  # El Proyecto 1 no guardaba la hora de apertura y cierre: se usan las del calendario.
  cargar votacion replica.election id,code,name,registration_deadline,voting_start,voting_end,state,opened_at,closed_at \
    "select id, code, name, registration_deadline, voting_start, voting_end, state, case when state <> 'PROGRAMADA' then voting_start end, case when state in ('CERRADA', 'PUBLICADA') then voting_end end from elections.election where $VISIBLES"
  cargar votacion replica.municipality election_id,code,department_code \
    "select distinct c.election_id, c.municipality_code, c.department_code from venues.center c join elections.election e on e.id = c.election_id where e.$VISIBLES"
  cargar votacion replica.ballot_entry \
    election_id,candidacy_id,position,municipality_code,candidate_name,party_name,party_acronym,photo_file_id \
    "select election_id, candidacy_id, position, municipality_code, candidate_name, party_name, party_acronym, photo_file_id from candidacies.ballot_entry"
  cargar votacion replica.voter \
    election_id,citizen_cui,table_id,center_id,department_code,municipality_code,registered_at \
    "select election_id, citizen_cui, table_id, center_id, department_code, municipality_code, registered_at from registration.voter_registration"
  # Participación y papeletas se copian por separado y en el orden de sus propias claves, que no guardan relación.
  cargar votacion voting.participation election_id,citizen_cui,table_id,voted_on \
    "select election_id, citizen_cui, table_id, voted_on from voting.participation order by election_id, citizen_cui"
  cargar votacion voting.ballot id,election_id,municipality_code \
    "select id, election_id, municipality_code from voting.ballot order by id"
  cargar votacion voting.selection ballot_id,position,candidacy_id,blank \
    "select ballot_id, position, candidacy_id, blank from voting.selection order by ballot_id, position"
  cargar votacion results.election_result \
    election_id,publication_status,tallied_at,preliminary_published_at,final_published_at \
    "select election_id, publication_status, tallied_at, preliminary_published_at, final_published_at from results.election_result"
  cargar votacion results.result_line \
    id,election_id,position,scope,scope_code,candidacy_id,candidate_label,party_label,votes,total_ballots,percentage \
    "select id, election_id, position, scope, scope_code, candidacy_id, candidate_label, party_label, votes, total_ballots, percentage from results.result_line"
  echo 'commit;'
} > "$trabajo/votacion.sql"

{
  echo 'begin;'
  # Los avisos heredados no provienen de un evento (event_id nulo); los pendientes se envían al arrancar.
  cargar notificaciones notifications.notification \
    id,recipient,process,process_ref,subject,body,reason,status,attempts,error,created_at,next_attempt_at,sent_at \
    "select id, recipient, process, process_ref, subject, body, reason, status, attempts, error, created_at, case when status = 'PENDIENTE' then now() end, sent_at from notifications.notification"
  echo 'commit;'
} > "$trabajo/notificaciones.sql"

for servicio in empadronamiento votacion notificaciones; do
  # Con el rol dueño de la base: la carga pasa por los mismos permisos y restricciones que el servicio.
  { echo "set role $servicio;"; cat "$trabajo/$servicio.sql"; } | en "$servicio"
done

comparar() {
  local antes despues
  antes="$(en monolito -c "select count(*) from $2")"; despues="$(en "$1" -c "select count(*) from $2")"
  echo "$2: $antes en origen, $despues en $1"
  [[ "$antes" == "$despues" ]] || { echo "Los totales no coinciden." >&2; exit 1; }
}
comparar empadronamiento registration.voter_registration
comparar votacion voting.participation
comparar votacion voting.ballot
comparar votacion voting.selection
comparar votacion results.result_line
comparar notificaciones notifications.notification
