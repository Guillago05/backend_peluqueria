-- Runs with the migration account, which owns the database (see docker/postgres/init/01-roles.sh).

-- Needed by the exclusion constraint on bookings (RNF-030): allows "=" on a uuid
-- and "&&" (overlap) on a time range inside the same constraint.
CREATE EXTENSION IF NOT EXISTS btree_gist;

-- One schema per module, plus "events" for Spring Modulith (modelo-de-datos.md 1.1 and 4.2).
CREATE SCHEMA appointment;
CREATE SCHEMA catalog;
CREATE SCHEMA barber;
CREATE SCHEMA customer;
CREATE SCHEMA notification;
CREATE SCHEMA security;
CREATE SCHEMA events;

-- The runtime account may use each schema and read/modify the data of every table that the
-- migration account creates in it from now on, but it cannot create or alter anything.
GRANT USAGE ON SCHEMA appointment, catalog, barber, customer, notification, security, events TO peluqueria_app;

ALTER DEFAULT PRIVILEGES IN SCHEMA appointment  GRANT SELECT, INSERT, UPDATE, DELETE ON TABLES TO peluqueria_app;
ALTER DEFAULT PRIVILEGES IN SCHEMA catalog      GRANT SELECT, INSERT, UPDATE, DELETE ON TABLES TO peluqueria_app;
ALTER DEFAULT PRIVILEGES IN SCHEMA barber       GRANT SELECT, INSERT, UPDATE, DELETE ON TABLES TO peluqueria_app;
ALTER DEFAULT PRIVILEGES IN SCHEMA customer     GRANT SELECT, INSERT, UPDATE, DELETE ON TABLES TO peluqueria_app;
ALTER DEFAULT PRIVILEGES IN SCHEMA notification GRANT SELECT, INSERT, UPDATE, DELETE ON TABLES TO peluqueria_app;
ALTER DEFAULT PRIVILEGES IN SCHEMA security     GRANT SELECT, INSERT, UPDATE, DELETE ON TABLES TO peluqueria_app;
ALTER DEFAULT PRIVILEGES IN SCHEMA events       GRANT SELECT, INSERT, UPDATE, DELETE ON TABLES TO peluqueria_app;
