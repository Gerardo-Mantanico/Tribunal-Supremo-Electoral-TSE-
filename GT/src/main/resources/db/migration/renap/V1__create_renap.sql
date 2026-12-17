CREATE SCHEMA IF NOT EXISTS renap;

CREATE TABLE renap.department (
    code varchar(4) PRIMARY KEY,
    name varchar(80) NOT NULL,
    synced_at timestamptz NOT NULL
);

CREATE TABLE renap.municipality (
    code varchar(6) PRIMARY KEY,
    name varchar(80) NOT NULL,
    department_code varchar(4) NOT NULL REFERENCES renap.department(code),
    synced_at timestamptz NOT NULL
);
