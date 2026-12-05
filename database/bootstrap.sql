-- Ejecutar como administrador de PostgreSQL, conectado a la base postgres.
-- La contraseña del rol de aplicación se establece luego con \password rutarent_app
-- desde psql: nunca debe escribirse en este archivo.
\set ON_ERROR_STOP on

DO $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'rutarent_owner') THEN
        CREATE ROLE rutarent_owner NOLOGIN;
    END IF;
    IF NOT EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'rutarent_app') THEN
        CREATE ROLE rutarent_app LOGIN;
    END IF;
END $$;
