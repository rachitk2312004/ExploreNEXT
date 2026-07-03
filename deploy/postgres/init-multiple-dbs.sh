#!/bin/bash
# Creates the per-service databases inside a single Postgres instance on first boot.
# Driven by POSTGRES_MULTIPLE_DATABASES (comma-separated) in docker-compose.prod.yml.
set -euo pipefail

if [ -n "${POSTGRES_MULTIPLE_DATABASES:-}" ]; then
  IFS=',' read -ra DBS <<< "$POSTGRES_MULTIPLE_DATABASES"
  for db in "${DBS[@]}"; do
    db_trimmed="$(echo "$db" | xargs)"
    echo "Ensuring database '$db_trimmed' exists"
    psql -v ON_ERROR_STOP=1 --username "$POSTGRES_USER" <<-EOSQL
      SELECT 'CREATE DATABASE $db_trimmed'
      WHERE NOT EXISTS (SELECT FROM pg_database WHERE datname = '$db_trimmed')\gexec
EOSQL
  done
fi
