#!/bin/sh
set -eu

if [ "$MINDOPS_DB_USERNAME" = "$MINDOPS_FLYWAY_USERNAME" ]; then
    echo "Application and Flyway database users must be different" >&2
    exit 1
fi

psql \
    --username "$POSTGRES_USER" \
    --dbname "$POSTGRES_DB" \
    --set=app_user="$MINDOPS_DB_USERNAME" \
    --set=app_password="$MINDOPS_DB_PASSWORD" \
    --set=flyway_user="$MINDOPS_FLYWAY_USERNAME" \
    --set=flyway_password="$MINDOPS_FLYWAY_PASSWORD" <<'SQL'
CREATE ROLE :"app_user" LOGIN PASSWORD :'app_password';
CREATE ROLE :"flyway_user" LOGIN PASSWORD :'flyway_password';

GRANT CONNECT ON DATABASE mindops TO :"app_user", :"flyway_user";
GRANT USAGE ON SCHEMA public TO :"app_user";
GRANT USAGE, CREATE ON SCHEMA public TO :"flyway_user";

ALTER DEFAULT PRIVILEGES FOR ROLE :"flyway_user" IN SCHEMA public
    GRANT SELECT, INSERT, UPDATE, DELETE ON TABLES TO :"app_user";

CREATE DATABASE mindops_test OWNER :"flyway_user";
SQL

psql \
    --username "$POSTGRES_USER" \
    --dbname mindops_test \
    --set=app_user="$MINDOPS_DB_USERNAME" \
    --set=flyway_user="$MINDOPS_FLYWAY_USERNAME" <<'SQL'
GRANT CONNECT ON DATABASE mindops_test TO :"app_user", :"flyway_user";
GRANT USAGE ON SCHEMA public TO :"app_user";
GRANT USAGE, CREATE ON SCHEMA public TO :"flyway_user";

ALTER DEFAULT PRIVILEGES FOR ROLE :"flyway_user" IN SCHEMA public
    GRANT SELECT, INSERT, UPDATE, DELETE ON TABLES TO :"app_user";
SQL
