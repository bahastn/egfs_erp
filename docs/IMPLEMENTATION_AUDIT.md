# EGFS-ERP Complete Implementation Audit

## Scope and evidence boundary

This audit covers every Java source file, MVC/REST-style endpoint, service, repository, entity, Thymeleaf template, JavaScript/CSS resource, security rule, Flyway migration, application profile, database fixture and automated test in the current project. It also uses the complete legacy matrices under `docs/traceability` and the read-only Asseal2005 evidence under `C:\Castle\Asseal2005_RE_Analysis`.

The legacy installation contains 407 form resources, 24,283 indexed methods, 123 physical Paradox tables and 589 report variants. Static recovery is not runtime proof: normal legacy UI execution remains blocked by the recorded instrumentation startup failure. Accordingly, this report distinguishes implemented target behavior from recovered legacy behavior and does not infer completion from an entity, repository or form name.

Current target inventory after the fixes:

- 49 main Java classes in `accounting`, `organization`, `security` and `shared` packages.
- 11 Thymeleaf templates, including shared fragments.
- One application JavaScript resource and one CSS resource.
- Six Flyway migrations; Hibernate uses `ddl-auto=validate`.
- native PostgreSQL MVC/service tests plus native PostgreSQL 16.16 service and embedded-Tomcat HTTP tests.

## Layer audit

### Controllers and routes

| Method and route | Purpose | Authorization | Result |
|---|---|---|---|
| GET `/login` | Database-backed form login page | Anonymous | Existing, tested |
| POST `/login` | Authenticate | Anonymous | Existing, success/failure tested |
| POST `/logout` | CSRF-protected logout | Authenticated | Existing, audited and tested |
| GET `/` | Group list, selection and selected-group account totals | Authenticated | Existing; empty-state cause identified |
| GET `/accounts` | Six recovered search modes, filters, sorting and pagination | `ACCOUNT_READ` or `ACCOUNT_WRITE` URL; service requires `ACCOUNT_READ` | Existing, tested |
| GET `/accounts/suggestions` | Fetch-compatible JSON account suggestions | Same account rules | Existing, tested |
| GET `/accounts/tree` | Hierarchy, expand/collapse, orphans and cycles | Same account rules | Existing, tested |
| GET `/accounts/{groupId}/{accountNumber}` | Group-scoped details, balances and relations | Same account rules | Existing, tested |
| GET `/accounts/{groupId}/new` | Create-account form; optional parent preselection | `ACCOUNT_WRITE` | Added and tested |
| POST `/accounts/{groupId}` | Validate and create account | `ACCOUNT_WRITE`, CSRF | Added and tested |
| GET `/accounts/{groupId}/{accountNumber}/edit` | Edit current migrated fields | `ACCOUNT_WRITE` | Added and tested |
| POST `/accounts/{groupId}/{accountNumber}` | Update without changing business number | `ACCOUNT_WRITE`, CSRF | Added and tested |
| POST `/accounts/{groupId}/{accountNumber}/delete` | Delete a childless account | `ACCOUNT_WRITE`, CSRF | Added and tested |
| GET `/configuration` | Configuration entry | `GROUP_WRITE` | Added; redirects to group list |
| GET `/configuration/groups` | Search/list groups and account counts | `GROUP_WRITE` | Added and tested |
| GET `/configuration/groups/new` | Empty-group form | `GROUP_WRITE` | Added and tested |
| POST `/configuration/groups` | Validate and create a user-supplied empty group | `GROUP_WRITE`, CSRF | Added and tested |
| GET `/configuration/groups/{groupId}/edit` | Group identity form | `GROUP_WRITE` | Added and tested |
| POST `/configuration/groups/{groupId}` | Update code/name/base-currency code | `GROUP_WRITE`, CSRF | Added and tested |
| POST `/configuration/groups/{groupId}/delete` | Delete an empty group | `GROUP_WRITE`, CSRF | Added and tested |

There are no JSON REST controllers beyond the account-suggestion endpoint. Unknown routes and missing object IDs still correctly return 404 through `error.html`; malformed numeric values and invalid enum/sort values return 400; denied users receive 403.

### Services and repositories

- `BusinessGroupService` reads all groups ordered by name and selects an explicit existing ID. It auto-selects only when exactly one group exists. Management methods add case-insensitive code uniqueness, search, account counts, empty-only deletion and service-level `GROUP_WRITE` checks.
- `AccountSearchService` always applies `groupId`; active filtering, six search modes, literal wildcard escaping, numeric parsing, allow-listed sorting and pagination are implemented. `ViewLevel` is displayed but not used as an authorization filter because its legacy semantics remain unresolved.
- `AccountDetailsService` resolves the account, parent and direct children within the same group. Cross-group IDs are not followed.
- `AccountHierarchyService` implements recovered `FatherNo < 1` roots and preserves orphans/cycles for inspection. It does not invent hierarchy aggregation.
- `AccountManagementService` adds permission-checked CRUD for migrated fields. It rejects duplicate numbers, missing/cross-group parents, self-parenting and new cycles. Account numbers are immutable during edit; childless deletion is enforced. Posted debit/credit totals and transaction dates are preserved rather than edited as opening balances.
- `AccountDashboardService` computes real total/active/detail counts and type counts for only the selected group.
- `AccountBalanceCalculator` preserves missing values and implements the recovered opening + debit − credit algebra.
- `BootstrapAdminInitializer` creates only an explicitly configured administrator; it neither resets existing passwords nor creates business data.
- `AuditService` records security events separately and joins business transactions for create/update/delete audit events.

### Entities and database relationships

- `BusinessGroup` maps `business_group`; `Account.groupId` maps the required foreign key to it. Java uses the scalar group ID rather than a lazy object association, consistent with `open-in-view=false`.
- `(group_id, account_number)` is unique. `Account.fatherNumber` is a recovered self-relation candidate, deliberately not a database foreign key because legacy orphans/cycles must survive migration and remain visible.
- `AppUser` ↔ `Role` and `Role` ↔ `Permission` are many-to-many through Flyway-created join tables.
- `AuditEvent` is standalone. Login, logout, group and account mutation events are covered.
- Only one of the 123 physical legacy tables has a partial target entity/read model. Thirty-one of 91 `Accounts.DB` fields are mapped. The other 122 physical tables are not silently treated as implemented.

### Templates, JavaScript and CSS

Existing dashboard, login, error, account search/details/tree and recursive tree fragments were inspected. The implementation adds real group list/form and account form templates, field-level validation, edit/add-child/delete actions, English/Arabic text and LTR/RTL rendering. No placeholder module pages were added.

`egfs.js` provides responsive navigation, confirmation handling, debounced Fetch suggestions, tree expand/collapse and data-driven Chart.js rendering. `egfs.css` provides the existing application shell and responsive management forms/tables. Bootstrap and Chart.js are served from pinned WebJars; there is no external CDN dependency.

### Configuration and initialization

- `application.yml` requires PostgreSQL and externalizes connection, server, formatting and bootstrap settings.
- `application-dev.yml` and inherited production settings use database/user `egfs_erp` with the standardized password; `application-prod.yml` enables template caching and secure cookies.
- `application-test.yml` declares the same PostgreSQL defaults; every database-backed Spring test overrides it with an isolated temporary database owned by `egfs_erp`.
- V1 creates security/audit and the initial admin role/read permission. V2 creates groups/accounts without group seed rows. V3 adds hierarchy fields. V4 repairs post-seed identity sequences. V5 adds `GROUP_WRITE` and `ACCOUNT_WRITE` to the admin role without adding business data. V6 adds the directly evidenced nullable GroupInfo general-information fields without defaults.
- `tools/db/provision-postgres.sql` and its shell/PowerShell wrappers create the standardized role/database only when missing, set the required password/ownership and grant privileges without dropping data. They were not executed against the existing production database.
- There is no general/group 227-field settings implementation, no Paradox importer and no configuration seed dataset.

## Dashboard investigation

The message **“No business groups are available.”** is rendered only when the repository result is empty:

```text
business_group table
  → BusinessGroupRepository.findAllByOrderByNameAsc()
  → BusinessGroupService.select(groupId)
  → DashboardController adds groups and selectedGroup
  → dashboard.html tests groups.isEmpty()
```

There is no group permission or active-status filter in this path. Dashboard access requires authentication, but not `ACCOUNT_READ`; this does not remove group rows. Statistics run only after a group is selected and are group-scoped. V8's `GroupInfoCompatibilityService` maps the six recovered GroupInfo display values for the selected group but does not filter, default or otherwise alter repository results.

V1–V6 contain no `INSERT INTO business_group`, so a fresh database intentionally shows this message. This is missing initialization/migrated data, not a Thymeleaf rendering defect. The empty state now links authorized users to real empty-group creation. Existing groups are listed and selected correctly in native PostgreSQL HTTP tests.

A PostgreSQL server and an EGFS process were observed on local ports 5432 and 8080 at the start of the audit. A read-only connection using the configured application username was rejected because no password was supplied. Credentials were not extracted from the process or secret files. Therefore the row count in that particular live database remains unverified; no rows were inserted and the pre-existing process was not restarted. It was no longer listening on port 8080 at the final check.

## 404 and navigation investigation

Before the fixes, every existing sidebar, selector, account detail, parent/child, tree, pagination, locale, asset and form URL had a matching current route or intentional error handler. No pre-existing internal navigation link was found to produce an unintended 404. The originally reported failing request URLs were not supplied, so they cannot be individually attributed.

The application was nevertheless missing all group-management and account-mutation mappings. Those verified workflow gaps are now implemented by the routes above. Redirects return actual details/list/group-selection routes, not nonexistent pages.

The native HTTP link crawler starts at the dashboard, search, tree, details and group configuration and follows every rendered internal `href`, including locale and add-child/edit links. All visited links return 200 or an intentional 302. Separate tests retain expected 404s for missing accounts/groups, expected 400s for malformed input and expected 403s for authorization; these are not broken routes.

## Original versus current functionality

| Module | Original recovered scope | Current state after fixes | Classification |
|---|---|---|---|
| M01 Chart of Accounts | 8 forms; full account actions/tabs | Search, details, hierarchy, add-child navigation and CRUD for 31 migrated fields | Partial; remaining tabs/actions open |
| M02 General Ledger and Journals | Journals, posting, review, merge | Not implemented | Missing |
| M03 Financial Statements and Closing | Statements, closing/equating | Not implemented | Missing |
| M04 Budgets, Cost Centers and Assets | Departments, financers, budgets, assets | Not implemented | Missing |
| M05 Inventory and Item Catalog | Items, stores and stock | Not implemented | Missing |
| M06 Manufacturing and Valuation | Production and valuation | Not implemented | Missing |
| M07 Sales and Receivables | Sales-facing workflows/reports | Not implemented | Missing |
| M08 Purchasing and Payables | Purchasing-facing workflows/reports | Not implemented | Missing |
| M09 Delivery, Quotations and Orders | Documents and conversion | Not implemented | Missing |
| M10 Cash and Treasury | Vouchers and multi-currency cash | Not implemented | Missing |
| M11 Banking and Cheques | Banks/accounts/cheque lifecycle | Not implemented | Missing |
| M12 Currencies and Multi-currency | Currency/rate workflows | Numeric codes only | Missing workflows |
| M13 Payroll and Employees | Employee/salary rules | Not implemented | Missing |
| M14 Tax, VAT and Customs | VAT/tax/import workflows | Not implemented | Missing |
| M15 POS and Cash Register | POS/register/exchange | Not implemented | Missing |
| M16 CRM, Contacts and Notes | Contacts, phones, notes | Account contact fields only | Mostly missing |
| M17 Reporting and Dashboards | Reports, graphs, dashboards | Real account totals/type chart only | Mostly missing |
| M18 Security and User Administration | Legacy users/privileges/activity | Modern login, roles, permissions and audit | Partial; user administration missing |
| M19 System and Group Configuration | 22 forms; group/general settings | Group CRUD/search/select, evidenced GroupInfo general-information fields, selector secondary-name/period columns and six-field compatibility card | Partial; 34-file lifecycle, startup and most settings/copy workflows missing |
| M20 Migration, Maintenance and Auditing | Doctor/import/export/maintenance | Business/security audit only | Mostly missing |
| M21 Integrations and Companions | Companion integrations | Not implemented | Missing |
| M22 Shared UI Resources | 249 component/library resources | Only new shared web fragments | Legacy components not migrated |
| M23 Native Runtime/Imports | RTL/DLL/native artifacts | Not target business functionality | Analysis-only inventory |
| M24 Business Partners | Dealer/customer/vendor/employee forms | Not implemented | Missing |
| M25 Shared Invoicing/Templates | Invoice/document templates | Not implemented | Missing |

The complete per-screen missing/partial list is `traceability/forms.csv`; every one of the 407 resources remains represented. Seven resources now have partial target mappings, and zero are marked fully reconstructed. All 589 reports remain unimplemented and output-unverified. See `UNRESOLVED_FUNCTIONALITY.md` for business-rule blockers and `LEGACY_COMPATIBILITY.md` for the bounded six-field compatibility layer.

## Database initialization requirements

1. Use a dedicated PostgreSQL 16+ database and login; do not point development at an existing production database.
2. Supply `EGFS_DB_URL`, `EGFS_DB_USERNAME` and `EGFS_DB_PASSWORD`; start the current JAR so Flyway applies V1–V7 and Hibernate validates the schema.
3. For the first administrator only, set `EGFS_BOOTSTRAP_ADMIN_ENABLED=true`, an admin username and an explicit password of at least 12 characters. Disable bootstrap after the controlled login.
4. Create a real, user-supplied empty group through **Configuration → Business groups**, or load genuine legacy groups through the future reconciled migration utility. No demo group, chart, currency or configuration values are required or inserted.
5. Existing installations apply V5–V6 before the new management and general-configuration actions can be used. Restart/deploy the updated application through the normal controlled release process; this audit did not alter the running instance.

## Automated verification

Final standard command: `bash ./mvnw clean verify`.

- 62 tests run, 0 failures, 0 errors, 1 skipped.
- The only skip is the optional Docker/Testcontainers test because Docker is unavailable; it is not a substitute for native PostgreSQL coverage.
- Fourteen existing native PostgreSQL tests are preserved: seven service/migration tests and seven real-HTTP tests. New configuration tests verify profile defaults, actual role ownership/login/create privileges, repeat provisioning, `dev` startup, `prod` configuration and all current migrations on isolated databases.
- Real HTTP verifies startup, database-backed login/logout, authorization, CSRF, empty and populated dashboards, group selection, group CRUD/search, evidenced secondary-name/period rendering and the six-field compatibility card, all six account search modes, suggestions, pagination/filtering, account CRUD, details, parent/child/tree behavior, English/Arabic, assets, validation, controlled errors and rendered internal navigation.
- Test business groups/accounts are synthetic isolated fixtures used only by tests. They are never packaged as seed data or inserted into the live database.
- Original legacy runtime parity, visual browser/JavaScript execution, actual live-database row counts and populated legacy-data reconciliation remain unverified.
