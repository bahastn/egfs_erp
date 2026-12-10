#!/usr/bin/env bash
set -euo pipefail

export PGHOST="${PGHOST:-localhost}"
export PGPORT="${PGPORT:-5432}"
export PGUSER="${PGUSER:-postgres}"
export PGDATABASE="${PGDATABASE:-postgres}"

: "${EGFS_DB_PASSWORD:?Environment variable EGFS_DB_PASSWORD must be set to a strong password}"

script_directory="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
psql --set=ON_ERROR_STOP=1 --set=EGFS_PASSWORD="$EGFS_DB_PASSWORD" --file="$script_directory/provision-postgres.sql"
