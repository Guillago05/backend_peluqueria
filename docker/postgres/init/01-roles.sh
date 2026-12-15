#!/bin/bash
# Runs once, as the PostgreSQL superuser, the first time the data volume is created
# (and in every Testcontainers test database). It creates what Flyway needs BEFORE the
# first migration: the two accounts and the database (modelo-de-datos.md 4.1).
#
# Required environment variables: DB_MIGRATION_PASSWORD, DB_APP_PASSWORD.
set -eo pipefail

: "${DB_MIGRATION_PASSWORD:?DB_MIGRATION_PASSWORD is required}"
: "${DB_APP_PASSWORD:?DB_APP_PASSWORD is required}"

psql -v ON_ERROR_STOP=1 --username "$POSTGRES_USER" --dbname postgres \
  -v migration_password="$DB_MIGRATION_PASSWORD" \
  -v app_password="$DB_APP_PASSWORD" <<'SQL'
-- Migration account: Flyway. Owns the database, so it can create schemas, tables and btree_gist.
CREATE ROLE peluqueria_migration LOGIN PASSWORD :'migration_password';

-- Runtime account: the application. It only reads and modifies data (granted by V001).
CREATE ROLE peluqueria_app LOGIN PASSWORD :'app_password';

CREATE DATABASE peluqueria OWNER peluqueria_migration;

-- Nobody connects by default; only the application account is let in (the owner always can).
REVOKE ALL ON DATABASE peluqueria FROM PUBLIC;
GRANT CONNECT ON DATABASE peluqueria TO peluqueria_app;
SQL
