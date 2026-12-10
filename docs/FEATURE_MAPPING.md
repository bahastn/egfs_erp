# Feature Mapping

## How to read this mapping

`traceability/forms.csv` assigns every one of the 407 recovered resources to a module. `traceability/methods.csv` does the same for all 24,283 function/method rows. Resource roles, VMT links, method addresses, pseudocode paths, recovery status and implementation status are retained.

Module ownership based on names is explicitly marked as inferred. Assignment to a module does not mean the feature is implemented or fully understood.

| ID | Business module | Primary recovered scope |
|---|---|---|
| M01 | Chart of Accounts | Accounts, account search/zoom, account details and hierarchy |
| M02 | General Ledger and Journals | Accounting transactions, journal documents, review/post/merge |
| M03 | Financial Statements and Closing | Balance sheets, close/equate workflows |
| M04 | Budgets, Cost Centers and Assets | Departments/projects, financers/donors, budgets and assets |
| M05 | Inventory and Item Catalog | Items, stores, stock documents, batches and serials |
| M06 | Manufacturing and Inventory Valuation | Production equations, manufacturing and valuation |
| M07 | Sales and Receivables | Sales-facing commands, customers and receivables reports |
| M08 | Purchasing and Payables | Purchase-facing commands, vendors and payables reports |
| M09 | Delivery, Quotations and Orders | Delivery notes, quotations, orders and conversion |
| M10 | Cash and Treasury | Receipt/payment vouchers, multi-currency sets and cash transactions |
| M11 | Banking and Cheques | Banks, bank accounts and cheque lifecycle |
| M12 | Currencies and Multi-currency | Currency names/rates, graphs and rate differences |
| M13 | Payroll and Employees | Salary reports and employee-related rules |
| M14 | Tax, VAT and Customs | VAT, income-tax add/deduct and import costs/statements |
| M15 | POS and Cash Register | Current/legacy registers, logs, favorites and POS exchange |
| M16 | CRM, Contacts and Notes | Contacts, phones, notes and messaging |
| M17 | Reporting and Dashboards | Report design/review, graphs and administrative dashboard |
| M18 | Security and User Administration | Users, permissions, activities, user switching and network users |
| M19 | System and Group Configuration | Main shell, groups, system/group settings and shared configuration |
| M20 | Data Migration, Maintenance and Auditing | Doctor, auditing, renumbering, recreation, import/export and logs |
| M21 | Integration and Companion Applications | Dialer, downloads, network/server and separate executables |
| M22 | Shared UI and Component-library Resources | TeeChart/QuickReport/VCL designers, selectors, calculators and shared forms |
| M23 | Native Runtime, RTL and External Imports | Unattributed native functions, RTL and DLL imports; not a business module |
| M24 | Business Partners | Shared dealer forms for customers, vendors and employees |
| M25 | Shared Invoicing and Document Templates | Shared invoices, services, cancellations and templates |

M22 and M23 prevent library/runtime artifacts from being mistaken for proven business screens. Library resources still remain in scope for dependency decisions and are not deleted from traceability.

## Feature-to-module matrix

The machine-readable source of truth is:

- `traceability/module_summary.csv`: per-module form, method, physical-table, report and implementation counts.
- `traceability/forms.csv`: original resource/class/caption, commands, controls/events/tables, target controller/service/entity/template and status.
- `traceability/methods.csv`: address, owner, method, module, pseudocode, partial call graph, recovery status and Java mapping.
- `traceability/tables.csv`: physical source path, record count, keys, candidate PostgreSQL table and migration status.
- `traceability/reports.csv`: all active/English/country variants, captions, datasets, SQL, script operation counts and target status.
- `traceability/evidence_manifest.json`: expected counts and source hashes.

Regenerate without changing source evidence:

```bash
python tools/generate_traceability.py C:/Castle/Asseal2005_RE_Analysis docs/traceability
```

The generator asserts exactly 407 forms, 24,283 methods, 123 physical tables and 589 report variants. It fails rather than silently emitting a partial inventory.

## Current implementation mapping

| Original feature | Original evidence | EGFS-ERP target | Status |
|---|---|---|---|
| Accounts index/search | Commands 2 and 3; `TAccountsForm`; `TAccZoomForm`; `Accounts.DB`; search selector and sort metadata | `AccountSearchController`, `AccountSearchService`, `Account`, `AccountRepository`, `accounting/accounts/search` | Read slice tested |
| Account detail review | `TAccountsForm` data fields, parent/child panels and balance metadata | `AccountDetailsController`, `AccountDetailsService`, `accounting/accounts/details` | Partial detail tested; most original tabs/actions open |
| Account hierarchy | Command 10; `TTreeSelectAccountForm`; `FatherNo`, `ChildsCount`, `ViewLevel`; `1.QRC` root filter | `AccountHierarchyController`, `AccountHierarchyService`, `accounting/accounts/tree` | Tree, expand/collapse, add-child navigation and orphan/cycle reporting tested |
| Empty-group configuration | `TNewGroupForm` empty-group option; `TSelectGroupForm` search/select/list controls | `BusinessGroupController`, `BusinessGroupService`, `BusinessGroup`, `configuration/groups/list` and `form` | User-supplied empty-group CRUD/search/select tested; copy/example/backup open |
| GroupInfo general information | `TGroupSettingsForm.DataSource=DM.GroupInfo`; general-info field bindings; 227-field physical schema | V6, `BusinessGroupForm`, existing group create/edit form | Evidenced general-information fields implemented without defaults; other settings, lifecycle and original runtime parity open |
| Group selector display | `TSelectGroupForm.FormShow@0x8eddc0` constructs name, secondary-name, financial-period and folder columns | Existing group list additionally renders secondary name and financial period | Bounded display slice tested on native PostgreSQL; folder path, cache/discovery, tree/sort and runtime parity open |
| Main-window GroupInfo synchronization | `TDM.GroupInfoAfterOpen@0xaf8c9c`; `FUN_009e8ee4@0x9e8ee4` copies six values | `GroupInfoCompatibilityService`, selected-group card in `dashboard` | Six-field compatibility slice implemented and target-tested; MainForm startup, dynamic menus, truncated FormShow branch and runtime parity open |
| Account balance display | `TAccountsForm.QueryCalcFields` at `0x9c1f70`; trial-balance `10.QRC` | `AccountBalanceCalculator`, account view DTO | Implemented algebra; legacy float/runtime parity open |
| Account create/edit/delete | Command 1, account form methods and shared base forms | `AccountManagementController`, `AccountManagementService`, `AccountForm`, `accounting/accounts/form` | Current 31-field CRUD, add-child navigation, validation, authorization and audit tested; full original lifecycle/tabs open |
| Command permissions | 335 command IDs and 336 defaults | Modern permission model | Legacy mapping unresolved |
| Reports | 589 QR2 variants, QRC/QRI and report operations | JasperReports catalog | Not implemented |

All unlisted original features remain incomplete. See `UNRESOLVED_FUNCTIONALITY.md` rather than treating an empty Java mapping cell as removal from scope.
