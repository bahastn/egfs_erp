# Database Migration

## Inventory and principles

The source contains 123 physical Paradox tables, 209 index files and 4,045 column rows. All parsed without structural errors; 111 tables have primary keys. Five secondary-index `refIntegrity` flags are not proof of declarative foreign keys.

`traceability/tables.csv` lists every physical table path, internal table name, hash, declared row count, fields, primary key, module, candidate PostgreSQL name and status. Duplicate physical files (for example country bank variants) remain separate source rows even when their logical candidate name matches.

Original Paradox files are opened only through read-only migration tooling. The current project does not alter or copy production data.

## Type transformation policy

| Paradox | Staging representation | PostgreSQL target policy |
|---|---|---|
| Short | Exact 16-bit integer | `smallint`, or `integer` when used as an identifier requiring growth |
| Long | Exact 32-bit integer | `integer`; surrogate internal IDs may be `bigint` |
| Alpha | Raw bytes plus detected/decoded text | `varchar(original declared length)` after encoding validation; never truncate silently |
| Number | Original IEEE value and canonical decimal text in staging | `numeric` after scale/range analysis; financial rounding parity must be specified |
| Logical | Boolean/nullable tri-state as actually encountered | `boolean`; source null behavior checked before `not null` |
| Timestamp | Raw value plus decoded local date/time | `timestamp` for legacy local business date/time; `timestamptz` only for audited system instants |
| Blob/Memo | Raw bytes and decoded content where applicable | `bytea`/`text`, retaining media type and original hash |

The initial account read model uses `numeric(19,4)` for financial values. This is a target design choice, not proof of the original rounding scale. A migration must measure source scales before finalizing the remaining financial columns.

## Group and key transformation

Original groups lived in separate directories. EGFS-ERP stores them explicitly in `business_group`. Business records carry `group_id`; `(group_id, account_number)` is unique for accounts. Surrogate internal IDs do not replace the legacy business number.

The account `FatherNo` self-reference is a confirmed application-level relation candidate. A foreign key is deferred until imported orphans/cycles are analyzed. Similar candidate relationships in the report Mermaid diagram are not automatically declared database constraints.

## Current implemented schema

- Flyway V1: users, roles, permissions, joins and authentication audit.
- Flyway V2: business groups and the initial account read model.
- Flyway V3: `ChildsCount` and `ViewLevel` hierarchy fields.
- Flyway V4: restart role/permission identity sequences at 2 after V1's explicit seed IDs. PostgreSQL `INSERT ... RETURNING id` tests confirmed generated IDs above 1.
- Flyway V5: add `GROUP_WRITE` and `ACCOUNT_WRITE` permissions and assign them to `ADMIN`; no business group, account, currency or configuration data is seeded.
- Flyway V6: add nullable target columns for the directly evidenced GroupInfo general-information fields, including original-style numeric percentages as `DOUBLE PRECISION`; no defaults or legacy configuration values are inserted.
- Flyway V7: add `journal_entry` and `journal_entry_line` tables for the first general-ledger slice, with group-scoped unique journal numbers, header/detail relationship, debit/credit numeric columns and status; no posting-side account balance updates or seeded data are included.
- Account columns preserve 31 original search/detail/balance/hierarchy fields, including `ChildsCount` and `ViewLevel`; the remaining source columns stay in the migration plan. Current-field account CRUD and empty-group CRUD are validated on PostgreSQL.
- Indexes cover group/name, English name, work/tax number and parent account candidates.

Only `EmptyDataFiles/Accounts.DB` has an initial target entity. The other 122 physical source tables remain planned, not migrated.

## PostgreSQL validation performed

Native PostgreSQL **16.16** is started through test-scoped Zonky Embedded Postgres 2.2.3 binaries. Fresh isolated databases are created in a temporary cluster under `target`, including `egfs_test_application`, `egfs_test_management`, `egfs_test_hierarchy`, `egfs_test_search`, `egfs_test_provisioning`, `egfs_accounts_service` and `egfs_accounts_http`. Each is owned by `egfs_erp`; the required role/password is used, and the default Zonky `user=postgres` URL parameter is removed. No existing or production database is connected to and no production/destructive operation is performed.

All current migrations V1–V7 pass with Hibernate schema validation, identity generation, numeric mappings, group/account unique constraints, account read/CRUD services, journal entry schema and real HTTP group/account management requests. `DatabaseConfigurationIntegrationTest` checks runtime profile defaults, actual role ownership/login/create privileges, repeated provisioning and Flyway. `DevelopmentProfileStartupIntegrationTest` and `ProductionProfileConfigurationIntegrationTest` verify actual `dev`/`prod` startup/configuration on separate isolated databases. Test data directories are cleaned at JVM shutdown. PostgreSQL binaries are test dependencies and are not packaged into the application JAR.

This validates the current target schema on PostgreSQL, not legacy runtime parity. Fixtures are synthetic values derived from recovered fields/rules; type and currency codes have no asserted legacy meaning. An upgrade rehearsal on a populated V3 database and validation with real migrated Paradox records remain open.

## Standard persistent PostgreSQL configuration

All runtime profiles use database/user `egfs_erp` with default JDBC URL `jdbc:postgresql://localhost:5432/egfs_erp`; the password is supplied through the `EGFS_DB_PASSWORD` environment variable and is not committed. `application-prod.yml` inherits the shared values. The complete JDBC host remains configurable through `EGFS_DB_URL`.

Automated tests do not require a system PostgreSQL installation and never use the production database. For persistent development, install PostgreSQL 16 using the official host installer, then run the idempotent provisioning script with an administrator connection:

```bash
export PGHOST=localhost
export PGPORT=5432
export PGUSER=postgres
export PGPASSWORD='<administrator-password>'
export EGFS_DB_PASSWORD='<set-strong-database-password>'
bash tools/db/provision-postgres.sh
```

PowerShell uses `.\tools\db\provision-postgres.ps1` after setting `$env:EGFS_DB_PASSWORD`. The SQL creates the role/database only when missing, sets the supplied password/ownership and grants database privileges. It contains no `DROP` or recreation operation and must be reviewed before any production run.

Start development with the standardized settings:

```bash
export SPRING_PROFILES_ACTIVE=dev
export EGFS_DB_URL=jdbc:postgresql://localhost:5432/egfs_erp
export EGFS_DB_USERNAME=egfs_erp
export EGFS_DB_PASSWORD='<set-strong-database-password>'
export EGFS_BOOTSTRAP_ADMIN_ENABLED=true
export EGFS_ADMIN_USERNAME=admin
export EGFS_ADMIN_PASSWORD='<at-least-12-character-development-password>'
export JAVA_HOME='C:\Castle\EGFS-ERP\.tooling\jdk-21.0.13.1+2'
bash ./mvnw spring-boot:run
```

Flyway runs automatically and Hibernate validates rather than creates/alters the schema. Disable bootstrap administration after the first controlled login. Tests register only isolated databases in a disposable cluster, with the same role/password, so standardization does not weaken production isolation.

## Separate Paradox migration utility

The production importer will be a separate command-line artifact, not a web controller. Its implementation is planned in Stage C and no Paradox driver is assumed before dependency validation.

Pipeline:

1. **Preflight:** require an explicit source root and separate PostgreSQL target; verify source hashes against a manifest; open source read-only.
2. **Extract:** write every source row to append-only staging with source path, source block/record position, raw values, decode status and import batch ID.
3. **Validate:** report malformed values, duplicate keys, encoding ambiguity, out-of-range numbers, orphan candidates and constraint violations.
4. **Quarantine:** retain rejected rows in the batch report and staging; never skip them silently.
5. **Transform:** apply a versioned per-table mapping after all blocking errors are resolved or explicitly reviewed.
6. **Load:** insert in dependency order in bounded transactions, with deterministic rerun behavior and no updates to original files.
7. **Reconcile:** compare per-table source/staging/target/rejected counts; validate relationships and financial totals by group/currency/document.
8. **Sign off:** emit machine-readable and human-readable reconciliation reports. Any unexplained difference fails the batch.

Required financial reconciliations include journal debit/credit totals, invoice header/detail/net/VAT totals, stock quantities/values, cheque totals, cash vouchers and trial-balance totals. Comparison tolerances must come from recovered rounding rules, not arbitrary epsilon values.

## Migration batch order

1. System/group metadata, lookups, users/defaults (after security mapping review).
2. Groups, currencies, accounts, departments, financers, stores and partners.
3. Items, banks, budgets, assets and reference data.
4. Journal headers/details and stock headers/details.
5. Invoices, delivery notes, quotations/orders and payment allocations.
6. Cheques, POS, tax/payroll and historical logs.
7. Report definitions and configuration variants.

Each batch requires PostgreSQL constraint/index validation and a rollback/recovery test before approval.
