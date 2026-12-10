# Implementation Progress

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
| C — Database | Accounts slice validated on PostgreSQL | V1–V4 validated on H2 and native PostgreSQL 16.16; 122 physical tables remain |
| D — Business modules | Account read-only slices validated | Search, suggestions, details, balances, hierarchy and group isolation tested on PostgreSQL and real HTTP; no module fully reconstructed |
| E — Reports | Not started | 589 reports inventoried |
| F — Testing | Current increment passed | 44 tests, 0 failures/errors; 12 native-PostgreSQL tests passed; 1 optional Docker test skipped |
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
- Three account resources linked to Java targets in the generated traceability matrix; no original form is marked fully reconstructed.

- Real PostgreSQL 16.16 validation of all four Flyway migrations, current Accounts services and 42 real HTTP requests through embedded Tomcat.
- Dedicated `dev` profile defaulting to `egfs_erp_dev`; test-only native PostgreSQL binaries are isolated under `target` and excluded from the production JAR.
- V4 corrects role/permission identity sequences after V1's explicit seed IDs; subsequent generated IDs were tested on PostgreSQL.
- Locale-switch links now preserve group, search, filter and pagination parameters.

## Verification log

### PostgreSQL integration and Accounts validation (current)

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
- Schema: V3 adds `ChildsCount` and `ViewLevel`; all three migrations and JPA mappings pass on H2. The PostgreSQL container test remains skipped because Docker is unavailable.
- Artifact: `target/egfs-erp.jar` contains the detail/tree templates, recursive tree fragment, hierarchy service and V3 migration, with Java class-file major version 65.
- Traceability: three partial form slices are mapped; the 407/24,283/123/589 source cardinalities remain unchanged.
- Integrity: original `Asseal.exe` and all tracked evidence hashes remain unchanged.

### Initial foundation verification (previous increment)

- Runtime: Temurin Java 21.0.13.1 LTS, local `.tooling` distribution.
- Command: `bash ./mvnw clean verify` with `JAVA_HOME` set to the Java 21 distribution.
- Result: **BUILD SUCCESS**; 24 tests run, 0 failures, 0 errors, 1 skipped.
- Coverage: balance calculation, group-isolated account search, all search field categories, literal wildcard handling, invalid numeric input, active filtering, sorting/pagination, real database-backed login, authorization, CSRF/logout auditing, MVC dashboard/search rendering, Fetch-compatible JSON suggestions, Arabic RTL, traceability counts and Flyway/JPA validation on H2.
- Skipped: `PostgreSqlMigrationIntegrationTest`, because Docker is unavailable. PostgreSQL compatibility is not claimed from the H2 run.
- Artifact: `target/egfs-erp.jar`; packaged main class is Java class-file major version 65 (Java 21), and account templates, migrations, Bootstrap, Chart.js and JasperReports were verified in the JAR.
- Integrity: original `Asseal.exe` and every source file listed in `evidence_manifest.json` still match their baseline SHA-256 hashes.

Earlier failed runs corrected an AuditService constructor-selection error and two Thymeleaf expression/test issues; they were not accepted as verification.

A documented design or compilable file is not marked as a tested feature before execution.

## Next controlled increments

1. Build the migration CLI and reconcile a synthetic Accounts copy before broader schema work.
2. Reconstruct the evidenced account create/edit lifecycle and remaining detail tabs in controlled slices.
3. Exercise a persistent development PostgreSQL instance and visual browser checks when available.
4. Continue module-by-module without dropping secondary forms or reports.
