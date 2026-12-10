$ErrorActionPreference = 'Stop'

if (-not $env:EGFS_DB_PASSWORD) {
    throw 'Environment variable EGFS_DB_PASSWORD must be set to a strong password'
}

$env:PGHOST = if ($env:PGHOST) { $env:PGHOST } else { 'localhost' }
$env:PGPORT = if ($env:PGPORT) { $env:PGPORT } else { '5432' }
$env:PGUSER = if ($env:PGUSER) { $env:PGUSER } else { 'postgres' }
$env:PGDATABASE = if ($env:PGDATABASE) { $env:PGDATABASE } else { 'postgres' }

$script = Join-Path $PSScriptRoot 'provision-postgres.sql'
& psql --set=ON_ERROR_STOP=1 --set=EGFS_PASSWORD="$env:EGFS_DB_PASSWORD" --file=$script
if ($LASTEXITCODE -ne 0) {
    throw "PostgreSQL provisioning failed with exit code $LASTEXITCODE"
}
