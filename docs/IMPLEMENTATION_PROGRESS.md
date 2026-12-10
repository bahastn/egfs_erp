# Implementation Progress

## Phase 0 — repository integrity and reproducible baseline

- **Status:** completed
- **Trigger:** public GitHub `master` branch at `https://github.com/bahastn/egfs_erp.git` was a partial snapshot. It contained documentation, `pom.xml`, the account read/search domain, security and organization entities, and migrations V1–V4. It was missing the management controllers and services, DTOs, account/group forms, migrations V5–V6, templates for group and account forms, tests, provisioning scripts and tooling.
- **Actions taken:**
  - Created a local tarball backup of `C:\Castle\EGFS-ERP` before any repository mutation.
  - Committed the complete local baseline to `main` as `bd3ea98`.
  - Created local safety branch `safety/phase0-baseline` pointing to the same commit.
  - Pushed `main` to the public repository.
  - Cloned the pushed commit into `C:\Castle\EGFS-ERP-fresh-clone`.
  - Verified `bash ./mvnw clean verify` on the fresh clone: **BUILD SUCCESS; 62 tests, 0 failures, 0 errors, 1 optional Docker-only skip**.
  - Provisioned a local PostgreSQL 12 database with `tools/db/provision-postgres.sh`.
  - Started the application with `dev` profile and bootstrap admin enabled using a new local development administrator password.
  - Exercised the implemented workflows through real HTTP integration calls: login, business-group create/list/edit, account create/search/details/tree, and Arabic/English locale switching.
  - Performed browser-automation verification with Playwright/Chromium against the running application:
    - Login, group create/list/edit/delete, account create/search/details/tree/edit/delete.
    - English LTR and Arabic RTL layout checks.
    - All visible sidebar navigation links in the tested slices returned successful responses.
    - Zero browser console errors and zero 4xx/5xx network responses.
    - Screenshots and machine-readable results recorded in a temporary workspace outside the repository.
  - Fixed one discovered UI defect: the business-group form name field allowed 120 characters in the browser while the server-side `BusinessGroupForm` limit is 50; `maxlength` was corrected to 50 in `templates/configuration/groups/form.html`.
- **Note:** the GitHub default branch remains `master` from the earlier incomplete snapshot; `main` now holds the complete baseline and should be set as the default branch through the GitHub web UI (`gh` CLI is not installed on this host).

## Current baseline

Project: EGFS-ERP  
Artifact: `egfs-erp`  
Base package: `com.egfs.erp`  
Database: `egfs_erp`  
Location on this host: `C:\Castle\EGFS-ERP`

| Stage | Status | Evidence |
|---|---|---|
| A — Analysis and architecture | Completed for the initial baseline | Complete generated matrices, source hashes, architecture and migration plans |
| B — Project foundation | Completed and verified | Maven/Spring Boot, security, bilingual UI, dashboard and error pages |
| C — Database | Accounts, group management and journal entry schema validated on PostgreSQL | V1–V7 validated on native PostgreSQL 16.16; 122 physical tables remain |
| D — Business modules | Account and group slices validated | Search, suggestions, details, balances, hierarchy, current-field account CRUD and empty-group CRUD tested on PostgreSQL and real HTTP; no module fully reconstructed |
| E — Reports | Not started | 589 reports inventoried |
| F — Testing | Current increment passed | 62 tests, 0 failures/errors; 14 existing native-PostgreSQL tests preserved plus new profile/configuration tests; 1 optional Docker test skipped |
| G — Linux deployment | Documented, not executed | Runbook only |

## Completed analysis outputs

- Parsed the full primary report and functional addendum, all checkpoint records, relevant inventories and all 1,210 pseudocode files without source modification.
- Generated 407 form rows, 24,283 method rows, 123 physical table rows and 589 report rows.
- Added reproducible generator with cardinality assertions and evidence hashes.
- Documented M01–M25 module assignments and prioritized workflows.

## Completed implementation slices

- Account search, six recovered search modes, allow-listed sorting, pagination and Fetch-compatible suggestions.
- Account balance algebra with missing-value preservation.
- Account detail review with group-scoped parent/child navigation and contact/balance/activity fields.
- Account hierarchy using the recovered `FatherNo < 1` root rule, `ChildsCount` and `ViewLevel`, with expand/collapse controls.
- Defensive orphan/cycle reporting that retains every account without inventing repair or hierarchy-aggregation rules.
- Seven legacy resources linked to Java targets in the generated traceability matrix; no original form is marked fully reconstructed.
- Empty-business-group create, search/list, dashboard selection, identity edit and empty-only delete, with `GROUP_WRITE`, CSRF, validation and audit events.
- Account create/edit/childless-delete and add-child navigation for the 31 migrated fields, with `ACCOUNT_WRITE`, group-scoped parent/cycle validation, preserved posting totals and audit events.
- Real PostgreSQL 16.16 validation of all seven Flyway migrations, current services and complete management workflows through embedded Tomcat.
- Real HTTP crawl of every rendered internal navigation link from dashboard, accounts, details, tree and configuration; no unintended 404 remained.
- Standardized `dev` and `prod` profiles on database/user `egfs_erp`; test-only native PostgreSQL binaries and isolated test databases are confined to `target` and excluded from the production JAR.
- V4 corrects role/permission identity sequences after V1's explicit seed IDs; subsequent generated IDs were tested on PostgreSQL.
- Locale-switch links now preserve group, search, filter and pagination parameters.
- V8 adds the bounded `GroupInfoCompatibilityService` six-field synchronization adapter and selected-group card, with direct service and native PostgreSQL HTTP assertions; unresolved startup/lifecycle behavior is excluded.

## Verification log

### Standardized PostgreSQL configuration (current)

- All runtime profiles now default to `jdbc:postgresql://localhost:5432/egfs_erp` and username `egfs_erp`; the password is supplied through the `EGFS_DB_PASSWORD` environment variable and is not committed. `application-prod.yml` inherits the shared defaults and `EGFS_DB_URL` keeps the host configurable.
- Added idempotent SQL and shell/PowerShell provisioning for the role, database, ownership and migration privileges. No provisioning was run against an existing production database.
- Removed the H2 test dependency and migrated every database-backed Spring test to isolated native PostgreSQL databases owned by `egfs_erp`. The test manager removes Zonky's `user=postgres` override and preserves the required role/password.
- Added profile resolution, actual role/ownership, repeat-provisioning, `dev` startup and `prod` configuration tests. `dev`/`prod` start against separate disposable databases and all seven migrations pass. Optional Testcontainers uses the same role in an isolated container database.
- Added `README.md`, protected deployment environment example and systemd unit; updated deployment, migration, security and architecture guidance. No Docker or CI configuration files existed.
- `bash ./mvnw clean verify`: **BUILD SUCCESS; 62 tests, 0 failures, 0 errors, 1 optional Docker-only skip**. Both provisioning wrappers passed syntax checks without executing SQL.

### V8 runtime-first startup and compatibility increment (previous)

- VM preparation is `BLOCKED`: the host is already virtualized, nested virtualization and SLAT are unavailable, Hyper-V management/Windows Sandbox are absent, feature inspection requires elevation, and no guest image/alternate hypervisor exists. No application launch was attempted. Executable and synthetic-copy hashes match exactly; see `runtime_vm_feasibility_v8.json`.
- Recovered 19 startup helpers and partial `MainForm.FormShow`. The merged set now contains 104 prioritized methods: 101 with pseudocode and three assembly-only. `FormShow` retains an unresolved alternate branch at `0x9e3e0e`, and `0x9ac8d4` does not establish the authentication decision.
- Individually inventoried seven `EmptyTempFiles` startup copy operations and 14 DB/PX sidecars, all empty. These are distinct from the 34 `EmptyDataFiles` group-creation families; see `mainform_startup_inventory_v8.json`.
- Added the bounded `GroupInfoCompatibilityService` six-field adapter and selected-group card. Two direct service tests and all seven native PostgreSQL real-HTTP tests passed; existing management tests also passed. `LEGACY_COMPATIBILITY.md` records the boundary and exclusions.
- Updated the V8 runtime comparison checklist and unresolved register without marking original runtime parity verified.
- Regenerated 412 tracking rows and an 8,586-node/11,990-edge dependency graph; four traceability tests passed. Seven forms have partial target mappings.
- `bash ./mvnw clean verify`: **BUILD SUCCESS; 58 tests, 0 failures, 0 errors, 1 optional Docker-only skip**; all 14 native PostgreSQL tests passed. The packaged JAR contains the compatibility service and updated templates, and the original executable hash is unchanged.

### V7 group lifecycle and BeforePost recovery (previous)

- Recovered all eight shared BeforePost callees with individual Evidence IDs. The three priority handlers remain independently assembly-only after four private-listing repair attempts; no validation rule was invented.
- Recovered 73 prioritized methods in total: 69 with pseudocode and four assembly-only. GroupSettings error/password branches, group-user inclusion/exclusion predicate, selector construction, GroupInfo open/post/backfill and the 34-table open loop are statically mapped.
- Individually inventoried all 34 EmptyDataFiles families and 161 sidecars. Every source table declares zero records. Recovered `Group.N` destination selection, file creation/copy operations and NewGroup's ignored copy-failure results; no seed data or rollback behavior was invented.
- Reviewed two pre-existing runtime logs without executing the original. Controlled startup/login/menu observation remains BLOCKED pending a disposable Windows VM.
- Implemented only the evidenced selector secondary-name and financial-period columns. native PostgreSQL management tests and native PostgreSQL real-HTTP tests assert their rendering. No V7 schema migration or configuration defaults were added.
- Regenerated 412 tracking rows and an 8,509-node/11,751-edge dependency graph. Three traceability tests preserve baseline cardinalities and V7 evidence boundaries.
- `bash ./mvnw clean verify`: **BUILD SUCCESS; 55 tests, 0 failures, 0 errors, 1 optional Docker-only skip**; all 14 native PostgreSQL tests passed. The packaged JAR contains the updated selector template and V1–V6 migrations.
- Detailed recovery records: `CONFIGURATION_RECOVERY.md`, `UNRESOLVED_FUNCTIONALITY.md`, `group_lifecycle_review.json`, `beforepost_shared_callee_review.json` and `beforepost_handler_recovery_review.json`.

### Evidence-driven configuration continuation (previous)

- Investigated the prior EPrivilege event without launching an unprotected target. The reported address lies outside the fixed-base PE image; no TLS callbacks are declared. Root cause remains unproven and safe replay is still blocked pending a disposable VM.
- Reused the existing healthy Ghidra 12.2/JDK toolchain. A 3 GiB bounded seeded run created all 4,988 RTTI functions with zero failures and no heap exhaustion. Across 27 prioritized methods, 23 produced pseudocode and four retain assembly-only results.
- Recovered GroupInfo's 227-field schema, one physical record, 216 data-aware bound fields, 11 unbound fields and the supplied template/system comparison. Template contents are not treated as defaults.
- Implemented V6 and the directly evidenced general-information controls with nullable fields and no defaults. This target slice is IMPLEMENTED, not VERIFIED for original runtime parity.
- Added 412 reconstruction tracking rows and an 8,387-node/11,410-edge dependency graph with explicit evidence and confidence boundaries.
- `bash ./mvnw clean verify`: **BUILD SUCCESS; 54 tests, 0 failures, 0 errors, 1 optional Docker-only skip**; 14 native PostgreSQL tests passed.
- Detailed recovery records: `RECONSTRUCTION_PLAN.md`, `CONFIGURATION_RECOVERY.md` and `UNRESOLVED_FUNCTIONALITY.md`.

### Group configuration and account management (previous)

- Command: `bash ./mvnw clean verify`.
- Result: **BUILD SUCCESS**; **53 tests run, 0 failures, 0 errors, 1 skipped**. The skip is only optional Docker/Testcontainers because Docker is unavailable.
- Native PostgreSQL 16.16: **14 tests passed** (seven service/migration tests and seven real-HTTP tests) against fresh isolated databases; Flyway applied V1–V5 and Hibernate validation passed.
- Real HTTP covered group create/search/select/edit/delete, account create/edit/search/details/tree/add-child/delete, login/logout, CSRF, permissions, validation, audit events, Arabic/English and controlled 400/403/404 responses.
- A recursive real-HTTP crawl visited every rendered internal link from the current primary screens; all returned 200 or intentional 302. Expected missing-object 404 tests remain separate and passing.
- native PostgreSQL MVC tests cover the truly empty dashboard and its group-creation path, duplicate/missing/self/cyclic parent validation, immutable account numbers, preserved posted totals, non-empty group deletion blocking and service/controller authorization.
- Packaged artifact: `target/egfs-erp.jar` includes the new controllers, templates and V5. The running pre-existing instance on port 8080 was not restarted or modified.
- Full findings and remaining modules: `IMPLEMENTATION_AUDIT.md` and `UNRESOLVED_FUNCTIONALITY.md`.

### PostgreSQL integration and Accounts validation (previous)

- Runtime: Temurin Java 21.0.13.1; native **PostgreSQL 16.16**, compiled by Visual C++ build 1944, 64-bit.
- Test implementation: Zonky Embedded Postgres 2.2.3 with test-scoped PostgreSQL 16.16.0 binaries. A temporary server and fresh databases `egfs_accounts_service` and `egfs_accounts_http` were created under `target`; no existing or production database was used.
- Command: `bash ./mvnw clean verify` with `JAVA_HOME` set to the local Java 21 distribution.
- Final result: **BUILD SUCCESS**; 44 tests run, 0 failures, 0 errors, 1 skipped. The skip is only the optional Docker/Testcontainers test because Docker is absent. All 12 native-PostgreSQL tests ran and passed.
- Flyway: fresh service and HTTP databases applied **V1, V2, V3 and V4 in order**. Hibernate `ddl-auto=validate` passed. Numeric mappings, the group/account unique constraint and post-seed identity IDs were checked.
- PostgreSQL service coverage (7 tests): all six search modes, Arabic/English values, group isolation, pagination, active filtering, literal wildcards, empty/invalid numeric queries, parent/child details, null/zero/negative roots, missing parents, self/circular references, `ChildsCount`, `ViewLevel`, both currency-balance bases, empty groups and service-layer permissions.
- Application startup: Spring Boot started successfully against `egfs_accounts_http`; embedded Tomcat started on ephemeral port 32900 with context path `/`.
- Real HTTP coverage (5 tests, 42 requests): 24 expected 200 responses, 10 expected 302 redirects, 2 expected 400 responses, 3 expected 403 responses and 3 expected 404 responses; **no HTTP 500**.
- Verified HTTP workflows: login success/failure, CSRF logout, dashboard, all Accounts pages, parent/child links, hierarchy integrity sections, JSON suggestions, pagination/filtering, English LTR and Arabic RTL, locale-link query preservation, static CSS/Bootstrap/Chart.js, anonymous redirects, restricted-user denial, malformed numbers/sorts and missing accounts/groups.
- Artifact: `target/egfs-erp.jar` contains `application-dev.yml`, V4 and the locale-navigation fix, remains Java class-file major version 65, and does not contain embedded PostgreSQL test binaries.
- Fixture boundary: test records are synthetic and derived from recovered field meanings and hierarchy rules. Account type/currency codes are test values, not assertions about legacy code meanings.
- Verification boundary: HTTP/HTML/assets were tested, but a visual browser/JavaScript execution session was not performed. No original runtime or production/migrated database comparison was made.
- Integrity: original `Asseal.exe` and all tracked evidence hashes remain unchanged.

Intermediate development failures were corrected (a Flyway test type, a nullable fixture value, and HTTP client assertions); none remained in the final verification.

### Account detail and hierarchy increment (previous)

- Runtime: Temurin Java 21.0.13.1 LTS.
- Command: `bash ./mvnw clean verify` with `JAVA_HOME` set to the local Java 21 distribution.
- Result: **BUILD SUCCESS**; 32 tests run, 0 failures, 0 errors, 1 skipped.
- New coverage: parent/child ordering, null/zero/negative roots, missing-parent reporting, circular/self references without dropped accounts, detail balances, group isolation, account detail/tree MVC rendering and permission enforcement.
- Schema: V3 adds `ChildsCount` and `ViewLevel`; all three migrations and JPA mappings pass on native PostgreSQL. The PostgreSQL container test remains skipped because Docker is unavailable.
- Artifact: `target/egfs-erp.jar` contains the detail/tree templates, recursive tree fragment, hierarchy service and V3 migration, with Java class-file major version 65.
- Traceability: three partial form slices are mapped; the 407/24,283/123/589 source cardinalities remain unchanged.
- Integrity: original `Asseal.exe` and all tracked evidence hashes remain unchanged.

### Initial foundation verification (previous increment)

- Runtime: Temurin Java 21.0.13.1 LTS, local `.tooling` distribution.
- Command: `bash ./mvnw clean verify` with `JAVA_HOME` set to the Java 21 distribution.
- Result: **BUILD SUCCESS**; 24 tests run, 0 failures, 0 errors, 1 skipped.
- Coverage: balance calculation, group-isolated account search, all search field categories, literal wildcard handling, invalid numeric input, active filtering, sorting/pagination, real database-backed login, authorization, CSRF/logout auditing, MVC dashboard/search rendering, Fetch-compatible JSON suggestions, Arabic RTL, traceability counts and Flyway/JPA validation on native PostgreSQL.
- Skipped: `PostgreSqlMigrationIntegrationTest`, because Docker is unavailable. PostgreSQL compatibility is not claimed from the native PostgreSQL run.
- Artifact: `target/egfs-erp.jar`; packaged main class is Java class-file major version 65 (Java 21), and account templates, migrations, Bootstrap, Chart.js and JasperReports were verified in the JAR.
- Integrity: original `Asseal.exe` and every source file listed in `evidence_manifest.json` still match their baseline SHA-256 hashes.

Earlier failed runs corrected an AuditService constructor-selection error and two Thymeleaf expression/test issues; they were not accepted as verification.

A documented design or compilable file is not marked as a tested feature before execution.

## Next controlled increments

1. Build the migration CLI and reconcile a synthetic Accounts copy before broader schema work.
2. Recover the unmapped account lifecycle handlers and remaining fields/tabs before expanding account mutation parity.
3. Exercise an authenticated persistent development PostgreSQL instance and visual browser checks when credentials/browser access are available.
4. Continue module-by-module without dropping secondary forms or reports.
