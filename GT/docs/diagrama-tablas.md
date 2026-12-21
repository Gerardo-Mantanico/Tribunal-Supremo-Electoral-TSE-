# Diagrama de tablas (modelo físico)

Generado a partir del esquema real que crean las migraciones de Flyway (`src/main/resources/db/migration/`).
Cada prefijo es un esquema de PostgreSQL (`parties_party` es `parties.party`). Solo hay llaves foráneas dentro
de un mismo esquema; entre esquemas viajan identificadores (`election_id`, `party_id`, `table_id`) sin FK.

| Módulo | Esquemas |
|---|---|
| `gestion` | `elections`, `venues`, `parties`, `candidacies` |
| `electorado` | `identity`, `renap`, `registration` |
| `voting` | `voting` |
| `results` | `results` |
| `platform` (soporte) | `files`, `notifications` |

```mermaid
erDiagram
    candidacies_ballot_entry {
        uuid election_id PK
        uuid candidacy_id PK
        varchar position
        varchar municipality_code
        varchar candidate_name
        varchar party_name
        varchar party_acronym
        uuid photo_file_id
    }
    candidacies_candidacy {
        uuid id PK
        uuid election_id
        uuid party_id
        varchar candidate_cui
        varchar candidate_name
        varchar position
        varchar municipality_code
        uuid photo_file_id
        uuid legal_doc_file_id
        varchar status
        bigint version
        timestamptz created_at
    }
    candidacies_candidacy_review {
        uuid id PK
        uuid candidacy_id FK
        varchar from_status
        varchar to_status
        varchar reason
        varchar actor
        timestamptz at
    }
    elections_election {
        uuid id PK
        varchar code
        varchar name
        timestamptz party_deadline
        timestamptz candidacy_deadline
        timestamptz registration_deadline
        timestamptz voting_start
        timestamptz voting_end
        varchar state
        bigint version
    }
    files_stored_file {
        uuid id PK
        varchar bucket
        varchar object_key
        varchar original_name
        varchar content_type
        bigint size_bytes
        varchar visibility
        varchar kind
        uuid owner_ref
        varchar uploaded_by
        timestamptz created_at
    }
    identity_account {
        uuid id PK
        varchar login
        varchar cui
        varchar email
        varchar password_hash
        varchar role
        timestamptz created_at
    }
    notifications_notification {
        uuid id PK
        varchar recipient
        varchar process
        uuid process_ref
        varchar subject
        text body
        varchar reason
        varchar status
        integer attempts
        varchar error
        timestamptz created_at
        timestamptz sent_at
    }
    parties_party {
        uuid id PK
        uuid election_id
        varchar name
        varchar acronym
        char phone
        uuid logo_file_id
        uuid document_file_id
        varchar representative_cui
        varchar status
        bigint version
        timestamptz created_at
    }
    parties_party_review {
        uuid id PK
        uuid party_id FK
        varchar from_status
        varchar to_status
        varchar reason
        varchar actor
        timestamptz at
    }
    registration_table_slot {
        uuid table_id PK
        uuid election_id
        uuid center_id
        varchar center_code
        varchar table_code
        varchar department_code
        varchar municipality_code
        integer capacity
        integer occupied
    }
    registration_voter_registration {
        uuid id PK
        uuid election_id
        varchar citizen_cui
        uuid table_id
        uuid center_id
        varchar department_code
        varchar municipality_code
        boolean enabled_at_registration
        timestamptz registered_at
    }
    renap_department {
        varchar code PK
        varchar name
        timestamptz synced_at
    }
    renap_municipality {
        varchar code PK
        varchar name
        varchar department_code FK
        timestamptz synced_at
    }
    results_election_result {
        uuid election_id PK
        varchar publication_status
        timestamptz tallied_at
        timestamptz preliminary_published_at
        timestamptz final_published_at
    }
    results_result_line {
        uuid id PK
        uuid election_id FK
        varchar position
        varchar scope
        varchar scope_code
        uuid candidacy_id
        varchar candidate_label
        varchar party_label
        integer votes
        integer total_ballots
        numeric percentage
    }
    venues_center {
        uuid id PK
        uuid election_id
        varchar code
        varchar name
        varchar address
        varchar department_code
        varchar municipality_code
    }
    venues_voting_table {
        uuid id PK
        uuid center_id FK
        varchar code
        integer capacity
    }
    voting_ballot {
        uuid id PK
        uuid election_id
        varchar municipality_code
    }
    voting_participation {
        uuid election_id PK
        varchar citizen_cui PK
        uuid table_id
        date voted_on
    }
    voting_selection {
        uuid ballot_id PK, FK
        varchar position PK
        uuid candidacy_id
        boolean blank
    }
    renap_department ||--o{ renap_municipality : FK
    parties_party ||--o{ parties_party_review : FK
    venues_center ||--o{ venues_voting_table : FK
    candidacies_candidacy ||--o{ candidacies_candidacy_review : FK
    voting_ballot ||--o{ voting_selection : FK
    results_election_result ||--o{ results_result_line : FK
```

`participation` y `ballot` no tienen relación entre sí a propósito: así no se puede unir ciudadano y voto.

## Restricciones principales

| Tabla | Restricción | Regla que protege |
|---|---|---|
| `elections.election` | `UNIQUE (code)`, `ck_election_deadlines` | Código único y orden de plazos |
| `elections.election` | `uq_single_active_election` (índice parcial) | Una sola elección no `PUBLICADA` |
| `venues.center` / `venues.voting_table` | `UNIQUE (election_id, code)` / `UNIQUE (center_id, code)`, `capacity > 0` | Códigos únicos y capacidad positiva |
| `parties.party` | `uq_party_name`, `uq_party_acronym`, `uq_party_repr` (parciales) | Unicidad entre partidos activos, sin distinguir mayúsculas ni espacios extremos |
| `candidacies.candidacy` | `uq_cand_person`, `uq_cand_pres`, `uq_cand_alc` (parciales), `ck_candidacy_municipality` | Una candidatura activa por persona y por cargo/ámbito; municipio solo en alcaldía |
| `registration.table_slot` | `CHECK (occupied >= 0 AND occupied <= capacity)` | Nunca se excede la capacidad |
| `registration.voter_registration` | `UNIQUE (election_id, citizen_cui)` | Un empadronamiento por elección |
| `voting.participation` | `PRIMARY KEY (election_id, citizen_cui)` | Un voto por ciudadano y elección |
| `voting.selection` | `PRIMARY KEY (ballot_id, position)`, `CHECK` de voto en blanco | Una selección por cargo |
| `results.result_line` | `uq_result_line`, `percentage` entre 0 y 100 | Sin líneas duplicadas |
| `identity.account` | `UNIQUE (login)`, `UNIQUE (cui)`, `ux_account_email` | Una cuenta por CUI y por correo |
