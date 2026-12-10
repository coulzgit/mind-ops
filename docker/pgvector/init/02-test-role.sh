#!/bin/sh
set -eu

: "${MINDOPS_PGVECTOR_TEST_PASSWORD:?Set MINDOPS_PGVECTOR_TEST_PASSWORD}"

psql --username "$POSTGRES_USER" --dbname "$POSTGRES_DB" --set=ON_ERROR_STOP=1 \
    --set=test_user="$MINDOPS_PGVECTOR_TEST_USER" \
    --set=test_password="$MINDOPS_PGVECTOR_TEST_PASSWORD" \
    --set=test_db="$POSTGRES_DB" <<'SQL'
CREATE ROLE :"test_user" LOGIN PASSWORD :'test_password';
GRANT CONNECT, TEMPORARY ON DATABASE :"test_db" TO :"test_user";
SQL
