# Linux Deployment

This is the production runbook target. Ubuntu deployment has not yet been executed or verified on this Windows development host.

## Build artifact

Requirements: Java 21 LTS, Maven wrapper, PostgreSQL 16+, Nginx and an Ubuntu service account.

```bash
cd /opt/egfs-erp
./mvnw clean verify
install -m 0644 target/egfs-erp.jar /opt/egfs-erp/releases/egfs-erp-<version>.jar
```

Run database-specific Testcontainers verification in CI before release. Do not deploy a build whose relevant tests are failing.

## PostgreSQL

Use the standardized role/database and idempotent provisioning script, after reviewing the target host and obtaining an administrator connection:

```bash
bash tools/db/provision-postgres.sh
```

The script creates `egfs_erp` role/database only when missing, sets the password supplied in the `EGFS_DB_PASSWORD` environment variable, assigns ownership and grants database privileges. It never drops or recreates an existing database. Role ownership supplies the schema/migration privileges required by Flyway. Production uses the same database name and role as development; only the JDBC host and password are environment-specific.

Store credentials in `/etc/egfs-erp/egfs-erp.env` with mode `0600`, owned by root or the service administrator. Start from `deploy/egfs-erp.env.example` and keep passwords out of logs.

Required environment:

```text
SPRING_PROFILES_ACTIVE=prod
EGFS_DB_URL=jdbc:postgresql://127.0.0.1:5432/egfs_erp
EGFS_DB_USERNAME=egfs_erp
EGFS_DB_PASSWORD=<set-strong-database-password>
EGFS_ADMIN_USERNAME=<initial-admin>
EGFS_ADMIN_PASSWORD=<initial-secret>
EGFS_BOOTSTRAP_ADMIN_ENABLED=false
```

Flyway migrates on startup. For large upgrades, backup first, review migration compatibility, run staging rehearsal and use a controlled migration step rather than automatic destructive changes.

## systemd

Use a dedicated `egfs-erp` system user and the supplied `deploy/systemd/egfs-erp.service` unit. Essential settings:

```ini
[Service]
User=egfs-erp
Group=egfs-erp
EnvironmentFile=/etc/egfs-erp/egfs-erp.env
ExecStart=/usr/bin/java -jar /opt/egfs-erp/current/egfs-erp.jar
SuccessExitStatus=143
Restart=on-failure
NoNewPrivileges=true
PrivateTmp=true
ProtectSystem=strict
ProtectHome=true
ReadWritePaths=/var/lib/egfs-erp /var/log/egfs-erp
```

Enable with `systemctl enable --now egfs-erp`; inspect with `journalctl -u egfs-erp`. Application listens on `127.0.0.1:8080` by default.

## Nginx and HTTPS

Terminate TLS at Nginx, redirect HTTP to HTTPS and proxy to embedded Tomcat. Forward `Host`, `X-Forwarded-For`, `X-Forwarded-Proto` and `X-Forwarded-Port`; restrict proxy access to the application. Use Certbot or the organization’s certificate process, enable renewal timers and test renewal.

Set appropriate security headers at Nginx without breaking Thymeleaf forms or downloads. A restrictive content security policy should be introduced after external script/style dependencies are audited.

## Backups

Automated PostgreSQL backups must use `pg_dump`/`pg_basebackup` as appropriate, encryption at rest, retention, off-host copies and monitoring. The Stage G backup timer should:

1. Dump database `egfs_erp` in custom format with a timestamp.
2. Write to a temporary file, verify successful exit and atomically rename.
3. Record checksum and backup metadata.
4. Apply documented retention without deleting the last known-good recovery point.
5. Alert on failure.

A backup is not considered valid until restore is rehearsed. Test `pg_restore` into an isolated database and run row-count/financial reconciliation. Never drop or overwrite the production database during rehearsal, and do not print the role password in logs.

## Upgrade and rollback

1. Announce maintenance and drain active users.
2. Backup and verify restore tooling.
3. Deploy a versioned JAR; keep the previous JAR and configuration.
4. Run migrations in staging/rehearsed production window.
5. Start service and check health, login, group selection and representative workflows.
6. Roll back the JAR only if database compatibility permits. Never attempt to reverse Flyway by editing executed migrations.
7. Restore the database only through an approved recovery decision because it can discard later transactions.

## Verification still required

Actual Ubuntu package names, file paths, systemd sandbox behavior, Nginx configuration, TLS renewal, backup schedule, restore and failover must be tested on the target Ubuntu environment before production readiness is claimed.
