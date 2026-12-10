# EGFS-ERP

Spring Boot, Thymeleaf, Flyway and PostgreSQL application. Java 21 and Maven wrapper are required; PostgreSQL 16+ is recommended.

## Standard PostgreSQL configuration

All runtime profiles resolve to these project defaults:

| Setting | Default |
|---|---|
| Engine | PostgreSQL |
| JDBC URL | `jdbc:postgresql://localhost:5432/egfs_erp` |
| Database | `egfs_erp` |
| Username | `egfs_erp` |
| Password | Set via `EGFS_DB_PASSWORD` environment variable |
| Driver | `org.postgresql.Driver` |

`application.yml` contains the shared defaults and leaves the database password unset. `application-dev.yml` uses the same values, and `application-prod.yml` inherits them. `application-test.yml` declares the same defaults, but Spring tests override the database name with isolated test databases. No test is allowed to use the production database.

The full JDBC URL and credentials can be overridden without changing application files:

```bash
export EGFS_DB_URL=jdbc:postgresql://database-host:5432/egfs_erp
export EGFS_DB_USERNAME=egfs_erp
export EGFS_DB_PASSWORD='<set-strong-database-password>'
```

The host therefore remains configurable while the database name and role stay standardized. Credentials are not written to application logs.

## Provision PostgreSQL

Run provisioning only with an administrator connection and after reviewing the target host. The scripts create the role if needed, set its required password from the `EGFS_DB_PASSWORD` environment variable, create the database if needed, assign ownership and grant database privileges. They are idempotent and never drop or recreate a database.

```bash
export PGHOST=localhost
export PGPORT=5432
export PGUSER=postgres
export PGPASSWORD='<administrator-password>'
export EGFS_DB_PASSWORD='<set-strong-database-password>'
bash tools/db/provision-postgres.sh
```

PowerShell:

```powershell
$env:EGFS_DB_PASSWORD = '<set-strong-database-password>'
.\tools\db\provision-postgres.ps1
```

The SQL can be reviewed as `tools/db/provision-postgres.sql`. It uses `IF NOT EXISTS`/existence checks and `ALTER` operations only, and receives the role password through a psql variable. Do not run it against a production server without an approved maintenance window and backup.

## Development

Create a local environment file that is not committed (`.env` and `application-local.yml` are ignored):

```bash
export SPRING_PROFILES_ACTIVE=dev
export EGFS_DB_URL=jdbc:postgresql://localhost:5432/egfs_erp
export EGFS_DB_USERNAME=egfs_erp
export EGFS_DB_PASSWORD='<set-strong-database-password>'
export EGFS_BOOTSTRAP_ADMIN_ENABLED=true
export EGFS_ADMIN_USERNAME=admin
export EGFS_ADMIN_PASSWORD='<at-least-12-character-development-password>'
bash ./mvnw spring-boot:run
```

Flyway applies migrations on startup and Hibernate validates the resulting schema. Disable bootstrap administration after the first controlled login.

## Production

`deploy/egfs-erp.env.example` contains the standardized production settings. Install it as `/etc/egfs-erp/egfs-erp.env` with mode `0600`, changing only the JDBC host and bootstrap settings required by the deployment. Keep the database name, role and required password consistent.

`deploy/systemd/egfs-erp.service` is the service unit. It reads credentials from the protected environment file and starts the versioned JAR. See `docs/LINUX_DEPLOYMENT.md` for build, Nginx, backup, restore and rollback instructions.

## Tests and migration verification

Current result: **62 tests, 0 failures, 0 errors, 1 optional Docker-only skip** from `bash ./mvnw clean verify`. The 14 pre-existing native PostgreSQL tests are preserved, and new profile/configuration tests pass. Provisioning shell and PowerShell syntax checks also pass without executing SQL.

```bash
bash ./mvnw clean verify
```

All database-backed tests use native PostgreSQL through Zonky Embedded Postgres. Each Spring test context registers an isolated database in a disposable cluster under `target`, owned by `egfs_erp`. The role uses the required password, and its login/create privileges and ownership are tested. Test databases include `egfs_test_application`, `egfs_test_management`, `egfs_test_hierarchy`, `egfs_test_search`, `egfs_test_provisioning`, `egfs_test_dev`, `egfs_test_prod`, `egfs_accounts_service` and `egfs_accounts_http`. The optional Docker test uses `egfs_test_containers`.

The test manager strips Zonky's default `user=postgres` URL parameter so the standardized role is used. No automated test drops, truncates or overwrites the production database. Test data directories are cleaned at JVM shutdown. Optional Docker/Testcontainers verification is separate and skipped when Docker is unavailable.

`DatabaseConfigurationIntegrationTest` checks profile defaults, actual role ownership/login privileges, repeated provisioning and all current Flyway migrations. `DevelopmentProfileStartupIntegrationTest` and `ProductionProfileConfigurationIntegrationTest` start the `dev` and `prod` profiles against separate isolated databases and verify the actual connection role, database name and migrations. Existing native PostgreSQL service and real-HTTP integration tests remain in force.

## Database backup and restore

Back up `egfs_erp` with `pg_dump` or `pg_basebackup`; do not print the role password in logs. Rehearse restoration only into an isolated database and reconcile counts and financial totals. Do not drop or recreate the source production database during a restore rehearsal. See `docs/LINUX_DEPLOYMENT.md` and `docs/DATABASE_MIGRATION.md`.
