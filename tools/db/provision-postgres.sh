#!/usr/bin/env bash
set -euo pipefail

export PGHOST="${PGHOST:-localhost}"
export PGPORT="${PGPORT:-5432}"
export PGUSER="${PGUSER:-postgres}"
export PGDATABASE="${PGDATABASE:-postgres}"

script_directory="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
psql --set=ON_ERROR_STOP=1 --file="$script_directory/provision-postgres.sql"
