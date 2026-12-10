# EGFS-ERP Architecture

## Purpose and evidence boundary

EGFS-ERP is a modular, server-rendered ERP application reconstructed from the read-only analysis of Asseal2005. Original resource names remain traceability identifiers only; the product name and displayed application identity are EGFS-ERP.

The source baseline is `C:\Castle\Asseal2005_RE_Analysis`. The requested `F:\Castle` location is not mounted on this host, so the project is at `C:\Castle\EGFS-ERP`. Neither the original installation nor the evidence directory is modified.

Static metadata is not runtime proof. A feature is marked implemented only for the behavior actually coded and tested. No original module is currently claimed to be fully reconstructed.

## Technology baseline

| Component | Version/decision |
|---|---|
| Java | Java 21 LTS; Maven compiler release 21 |
| Spring Boot | 3.5.16 stable; Spring Framework 6.2.19 and Spring Security 6.5.11 from the resolved build |
| Persistence | Hibernate 6.6.53.Final, Flyway 11.7.2 and Spring Data 2025.0.13 from the resolved build |
| Build | Maven 3.9.11 wrapper; `egfs-erp` artifact |
| Database | PostgreSQL 16 or newer; production migrations through Flyway only |
| UI | Thymeleaf, HTML5, CSS3, Bootstrap 5.3.8, JavaScript/Fetch, Chart.js 4.6.3 through WebJars |
| Reporting | JasperReports 7.1.1; PDF and XLS exporters, browser print flow |
| Tests | JUnit 5, Mockito, Spring Boot Test, native PostgreSQL 16.16 tests through Zonky Embedded Postgres 2.2.3, and Testcontainers 1.21.4 for optional Docker verification |
| Runtime | Embedded Tomcat; Ubuntu, Nginx, systemd and HTTPS in production |

Versions are pinned in `pom.xml`; Boot-managed versions above were confirmed from the resolved dependency build. Other transitive versions remain available from the effective POM rather than being copied here without verification.

## Architecture style

A single deployable modular monolith is used. Business modules communicate through Spring service interfaces and domain events inside transaction boundaries. There are no network calls between modules and no microservice infrastructure.

Each business package owns its controllers, application services, domain model, repositories, DTOs and validators. Shared code is limited to cross-cutting concerns.

```text
com.egfs.erp
├── accounting          chart of accounts, ledger and journals
├── inventory           items, stores, valuation and manufacturing
├── sales / purchasing  party-facing commercial workflows
├── invoicing           shared invoice documents and templates
├── treasury            cash, receipts, payments and multi-currency
├── banking             banks and cheque lifecycle
├── tax                 VAT, income tax and customs
├── payroll             employees and salaries
├── pos                 cash register, station and POS exchange
├── partners            customers, vendors and employees
├── reporting           report catalog, execution and export
├── administration      groups, configuration and maintenance
├── security            authentication, authorization and audit
└── shared              configuration, errors, utilities and UI advice
```

The complete M01–M25 source-oriented module assignment is in `FEATURE_MAPPING.md` and `traceability/forms.csv`. Target packages may combine source modules when a shared aggregate is evidenced, but the original IDs remain in the matrix.

## Layer rules

- Controllers bind and validate HTTP input, select views and return responses. They do not contain business calculations.
- Services own use cases, authorization-sensitive operations and transaction boundaries.
- Repositories expose persistence queries. Dynamic criteria use parameterized JPA specifications and allow-listed sort fields.
- Entities protect persistence invariants; DTOs define page/API contracts.
- Bean Validation and dedicated validators handle input and cross-field rules.
- Thymeleaf templates render view models only. Business rules and SQL are prohibited in templates.
- Financial values use `BigDecimal` at Java boundaries. Legacy floating-point and rounding parity must be tested before posting calculations are accepted.
- Original group directories map to explicit `business_group` records. Business keys are unique per group; no cross-group merge is implicit.

## Module completeness contract

A module slice is complete only when all of these are true:

1. Its forms, controls, events, methods, tables, commands and reports link to source evidence.
2. Recovered rules are implemented as executable specifications with tests.
3. Inferred behavior is labeled and separated from confirmed behavior.
4. PostgreSQL migrations and repository integration tests pass.
5. Authorization, CSRF, validation and audit behavior are tested.
6. The complete workflow is exercised through MVC, not just compilation.
7. Golden comparisons against the original are recorded, or the absence of runtime comparison remains an explicit blocker.

A passing new-application test proves the new implementation, not parity with unobserved legacy runtime behavior.

## Data architecture

Flyway migrations are immutable and ordered. Initial migrations establish security/audit, groups and the account read model. Future document models must use header/detail aggregates, deterministic legacy identifiers, optimistic/pessimistic locking where evidenced, and explicit database transactions.

Uncertain foreign keys are documented as candidates and are not enforced until migrated data is checked for orphans. Original records are never silently discarded. Data import runs through staging, rejection/quarantine reports, reconciliation and an auditable commit step.

## Security architecture

Form login uses Spring Security sessions, BCrypt password hashes, role/permission authorities, CSRF tokens and secure cookie settings. Authorization is required at both controller and service/use-case boundaries for sensitive operations. Security events and business mutations are audited.

There is no default production administrator password. Bootstrap requires an explicit environment-provided password and is disabled by default. Legacy password semantics are not assumed compatible with modern hashes.

## Reporting architecture

Each original QR2/QRC/QRI variant remains a separate catalog row until equivalence is proven. Report implementations use typed parameter DTOs, dedicated query services, JasperReports templates and output adapters for HTML preview, PDF, Excel and print. QRC calculations become tested Java specifications rather than template script.

## UI and localization

The base layout provides responsive sidebar/top navigation, global search, alerts, confirmation dialogs, pagination, sortable tables and accessible forms. Message bundles support English and Arabic; a locale resolver switches LTR/RTL and translations. Date/number patterns are configuration-backed. Charts use real query results, never hardcoded demonstration totals.

## Implementation roadmap

### Stage A — Analysis and architecture

- Read and hash the primary report, addendum, checkpoint, inventories and all 1,210 pseudocode files.
- Generate complete form/method/table/report matrices and module ownership.
- Prioritize workflows and record unknowns.
- Deliver architecture, migration plans and traceability generator.

### Stage B — Foundation

- Maven/Spring Boot project, PostgreSQL/Flyway configuration and production profile.
- Security, roles/permissions, login/logout, bootstrap administrator and audit.
- Base design system, English/Arabic and LTR/RTL, dashboard and error handling.
- Unit, MVC, security and persistence tests.

### Stage C — Database

- Convert all physical schemas in controlled batches, starting with reference/master data and accounting documents.
- Validate keys, candidate relations, indexes, nullability, encoding, numeric scale and date semantics.
- Build a separate read-only Paradox migration CLI with staging and reconciliation.
- Require PostgreSQL Testcontainers or a real PostgreSQL validation run before approving each batch.

### Stage D — Business vertical slices

1. Account search/read model (implemented).
2. Account detail and hierarchy read model (implemented; original actions remain open).
3. Account create/edit/delete lifecycle for currently migrated fields, add-child navigation and permissions (implemented; additional fields/tabs and original lifecycle parity remain open).
4. Journal documents and balanced posting.
5. Items/stores and stock documents.
6. Shared invoices and their accounting/stock effects.
7. Receipts/payments, cheques and banks.
8. VAT/tax/customs, payroll and closing.
9. POS and companion integrations after isolated protocol analysis.
10. Administrative, maintenance and secondary screens without omission.

### Stage E — Reports

Migrate by business family: chart/trial balance, inventory, invoices/delivery, treasury, cheques, tax/payroll, parties/POS, then administration and country variants. Compare inputs, grouping, sorting, totals and rendered outputs.

### Stage F — Verification

Maintain unit, repository, security, workflow, migration and golden-output suites. Add controlled legacy runtime comparisons when the disposable VM becomes available.

### Stage G — Production

Produce the executable JAR and validate Ubuntu/PostgreSQL/Nginx/systemd/HTTPS, backup/restore, rollback and upgrades in a staging environment before production release.

## Critical workflow priorities

| Priority | Workflow | Main evidence | Current state |
|---|---|---|---|
| P0 | Authenticate and authorize commands | Users, privileges, command dispatcher | Modern foundation only; legacy semantics open |
| P0 | Open/select business group | Group forms, GroupInfo and paths | Empty-group CRUD, search and selection implemented; filesystem/copy/general settings open |
| P1 | Search and review accounts | Commands 2/3, TAccountsForm, TAccZoomForm | Search and detail slices implemented; current-field CRUD also tested |
| P1 | Review account hierarchy | Command 10, TTreeSelectAccountForm and FatherNo evidence | Read-only hierarchy implemented; original actions open |
| P2 | Create/edit chart hierarchy | Commands 1/10 and account methods | Current migrated fields and add-child navigation implemented; full legacy lifecycle/fields open |
| P2 | Enter and post balanced journals | Commands 4/5/11/12 | Pending |
| P3 | Item/store setup and stock movement | Commands 21–29 | Pending |
| P3 | Invoice lifecycle with VAT and stock/account effects | Commands 61–72 and invoice scripts | Pending |
| P4 | Delivery-to-invoice conversion | Commands 81–87 | Pending |
| P4 | Receipt/payment and cheque lifecycle | Commands 41–59 and 101–114 | Pending |
| P5 | Financial statements and period closing | Command 6 and report families | Pending |
| P5 | POS exchange and companions | Commands 74–77/983–987 and separate PE files | Blocked pending isolated analysis |
