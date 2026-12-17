CREATE SCHEMA IF NOT EXISTS identity;

CREATE TABLE identity.account (
    id uuid PRIMARY KEY,
    login varchar(40) NOT NULL UNIQUE,
    cui varchar(13) UNIQUE,
    email varchar(254) NOT NULL,
    password_hash varchar(100) NOT NULL,
    role varchar(12) NOT NULL CHECK (role IN ('ADMIN', 'REVIEWER', 'CITIZEN')),
    created_at timestamptz NOT NULL DEFAULT now(),
    CONSTRAINT ck_account_citizen_cui CHECK (role <> 'CITIZEN' OR cui IS NOT NULL)
);
