-- Executed by psql on a fresh PostgreSQL volume and by content-db-init on startup.
-- CREATE DATABASE must run outside a transaction. Keep each statement separate.
\set ON_ERROR_STOP on
SELECT format('CREATE DATABASE %I', name)
FROM (VALUES ('mychoice_questions'), ('mychoice_moderation')) AS required(name)
WHERE NOT EXISTS (SELECT 1 FROM pg_database WHERE datname = required.name)
ORDER BY name
\gexec
