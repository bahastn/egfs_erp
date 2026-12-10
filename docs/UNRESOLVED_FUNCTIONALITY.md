# Unresolved Functionality

This register is deliberately broad. Account search, detail, hierarchy and current-field CRUD slices, empty-group configuration CRUD and the modern application foundation are implemented and tested. No original business module is fully reconstructed.

## Investigation blockers

1. Controlled normal legacy runtime behavior has not been observed in a safe VM. The previous instrumented attempt stopped with `EPrivilege` before the main UI. Continuation analysis found that the reported address lies outside the fixed-base PE image and that no TLS callbacks are declared; this supports, but does not prove, instrumentation/runtime incompatibility. Two distinct pre-existing `AssealDump.txt` logs were also reviewed: one records startup/group open/close and the other startup/HCheck, but neither is attributable to the instrumented process or supplies login/UI/menu evidence. V8 host assessment confirmed that the host is already virtualized, nested virtualization and SLAT are unavailable, Hyper-V management and Windows Sandbox are absent, feature inspection requires elevation, and no guest image/alternate hypervisor is available. A safe uninstrumented replay remains blocked pending an external/disposable VM or elevated network controls. See `RECONSTRUCTION_PLAN.md`, `runtime_continuation.json`, `runtime_dump_review.json` and `runtime_vm_feasibility_v8.json`.
2. Configuration-dependent/runtime-created screens and commands remain unknown. Recovered GroupSettings create/show code confirms dataset-driven configuration choices and state-dependent captions/availability, but the actual runtime variants and global-state meanings have not been observed.
3. RTTI recovery has advanced: a bounded 3 GiB Ghidra run applied all 4,988 function seeds with zero failures and no heap exhaustion. The 3,788 historical unavailable rows now carry `rtti-confirmed-ghidra-function-seeded`. This resolves function-entry creation, not all method bodies or runtime behavior. Individual pseudocode/assembly recovery and indirect-call analysis remain open. Across 104 prioritized methods, 101 have pseudocode and three remain assembly-only. `MainForm.FormShow` and the `0x9ac8d4` authentication decision are only `pseudocode-recovered-partial-control-flow`; their alternate paths contain invalid control transfers and do not establish complete startup or login behavior. Newly discovered non-RTTI helpers are retained in incremental recovery outputs without changing the original 24,283-row baseline cardinality.
4. Three previously null pseudocode results remain priority investigations. `TMultiMoneyIOForm.QueryBeforePost` has 343 assembly instructions and 14 resolved callees but overlapping instructions at `0x933e1d–0x933e1e`; `TCashTransactionsForm.QueryBeforePost` has 299 instructions and 13 resolved callees with an overlap at `0x93a150–0x93a157`; `TDeliveryNotesForm.QueryBeforePost` has 361 instructions and 16 resolved callees with an overlap at `0x94ab57–0x94ab59`. Each also enters repeated byte regions with direct calls outside the PE image. Four private-listing repair attempts, including bounded region exclusion and decompiler-cache flushing, did not recover pseudocode. All eight shared callees were recovered with individual Evidence IDs in `beforepost_shared_callee_review.json`; the handlers retain independent assembly-only statuses in `beforepost_handler_recovery_review.json`. No complete validation rule is claimed.
5. Indirect calls, exception handlers and truncated value-flow limit dispatcher/method conclusions.
6. Declarative foreign keys/actions, views, stored procedures and external constraints remain unknown.
7. Exact Delphi/third-party versions and some runtime dependency behavior remain unresolved.
8. Companion executable internals are outside the main executable analysis.

## Feature completeness

- Forms: 407/407 inventoried; 0 fully reconstructed. Seven resources have partial target representations. `reconstruction_tracking.csv` separately records INVESTIGATION_REQUIRED, PARTIALLY_UNDERSTOOD, IMPLEMENTED and BLOCKED; no current target slice is marked VERIFIED for original runtime parity.
- Methods: 24,283/24,283 indexed; account-search/balance-related methods and 104 prioritized configuration/startup/BeforePost dependency methods have been reviewed for current slices. All original workflows remain otherwise unimplemented.
- Tables: 123/123 indexed; one account read model partially implemented; 122 physical tables lack target entities/migrations.
- Reports: 589/589 indexed; 0 reconstructed or output-verified.
- Commands: all 335 remain in scope. Legacy permission tuples and complete dispatcher semantics are unresolved. Modern `ACCOUNT_WRITE` and `GROUP_WRITE` are target permissions, not claims of recovered legacy gates.
- Data migration: separate Paradox CLI, staging, quarantine and reconciliation remain to be built.
- POS/companions/integrations: protocols, transactions, security and failure recovery are not implemented.

## Group and account slice limitations

Business-group CRUD creates only groups from explicit user input. V6 implements the directly evidenced GroupInfo general-information fields without defaults; V7 renders the evidenced secondary-name and financial-period selector columns with native PostgreSQL HTTP assertions. V8 adds a bounded `GroupInfoCompatibilityService` for the six-field main-window synchronization and displays those values on the selected-group dashboard card. Legacy destination-path handling, the 34-table filesystem initialization/opening sequence, seven startup temporary-table copies, examples, backup restore, copy-from-group, group tree/cache/discovery behavior, the remaining GroupInfo fields, lifecycle validation, account defaults and configuration-dependent behavior remain unimplemented. No configuration seed data has been invented. See `CONFIGURATION_RECOVERY.md`, `LEGACY_COMPATIBILITY.md` and `group_lifecycle_review.json`.

The empty GroupInfo template and system record differ only in `DataVersionNo` and `AddDeductMode` among non-withheld decoded fields. This is not accepted as proof of initialization defaults.

Account create/edit/childless-delete and add-child navigation are implemented for the 31 migrated fields. The account pages do not yet implement the remaining original hierarchy commands, notes, images, contact relationships, distributions, depreciation, employee fields, approval, dashboard additions, graphs, other-currency actions, transaction drill-through, printing or original shortcut behavior. Parent/child review and expand/collapse navigation are implemented. The complete legacy create/post/delete lifecycle remains unverified because its key handlers lack recovered pseudocode.

Orphan and circular `FatherNo` relationships are displayed as data-quality issues. They are not automatically repaired. Hierarchy balance aggregation is not implemented because the current evidence does not establish complete runtime aggregation behavior.

The displayed balance algebra is supported by report script and pseudocode evidence, but original extended-precision/floating-point rounding and runtime calculated-field behavior still require golden comparison. Account type/currency codes are displayed numerically until lookup migration is implemented.

Pagination and modern permission checks are new technical behavior and must not be mistaken for recovered legacy rules.

## Database and business rules still open

- Exact required/default values, nullability and validation messages per form. GroupSettings assembly now establishes the `0x8dcc04` error flag and active-password mismatch abort paths. `FUN_009ace18` performs inclusion/exclusion tests, with an optional second test, but the semantic names of its selection strings/modes are unresolved. Conditional GroupInfo template backfill is distinct from unconditional creation defaults. Lock-editing password behavior is documented statically but not implemented because legacy password storage/migration semantics remain unresolved. See `group_settings_validation_review.json`.
- Original empty-group filesystem initialization: all 34 `EmptyDataFiles` entries are individually inventoried with 161 physical sidecars; every source table declares zero records. The wildcard copier opens sources and creates/copies destination files, but NewGroup ignores copy-failure returns and continues. GroupInfo is handled separately before optional branches. The current transactional PostgreSQL group-row action does not reproduce that lifecycle, its path construction or its non-atomic failure behavior. See `new_group_emptydatafiles.json` and `group_lifecycle_review.json`.
- Original group opening is mapped from selector path components through GroupInfo synchronization, index setup and the 34-table open loop. Optional repair and conditional GroupInfo backfill have separate flags and exception paths. The current group-ID-only dashboard selection does not reproduce filesystem discovery, `GroupsList.DB`, paths, repair, database aliases or the table-opening lifecycle.
- `MainForm.FormShow` has only partial pseudocode. Its recovered zero-result continuation copies seven `EmptyTempFiles` detail-table families; the alternate branch at `0x9e3e0e` remains unresolved. Application entry performs configuration initialization, constructs main/data modules and evaluates `0x9ac8d4` before the message loop, but that authentication decision is also partial and does not establish acceptance, denial or cancellation. Actual login screens, menu variants and startup runtime ordering are still not observed. See `mainform_startup_inventory_v8.json`, `startup_lifecycle_review_v8.json` and the V8 runtime checklist.
- Legacy encodings and Arabic collation/search normalization.
- Numeric scales, rounding, date/time and Hijri conversion behavior.
- Posting/locking/isolation/retry boundaries and failure recovery.
- Document numbering, cancellation, posting, merging, renumbering and recreation.
- Invoice VAT/discount/bonus/aging rules outside specific recovered report contexts.
- Inventory valuation, costing, manufacturing, expiry/serial and negative-stock rules.
- Cheque state transitions and fees/currency differences.
- Payroll/tax formulas and country variants.
- Original report layout, grouping, totals, amount-in-words, printer/PDF output and all variants.

## Environment and verification gaps

- Requested `F:\Castle` is unavailable; work is in `C:\Castle\EGFS-ERP`.
- Java 21 was obtained locally as Temurin 21.0.13.1 under `.tooling`; the final `clean verify` passed 62 tests with no failures/errors. The available Maven runtime used Java 22 with compiler release 21.
- Native PostgreSQL 16.16 validation passed for V1–V6, all current Accounts and group-management services and real HTTP workflows. Tests use fresh isolated databases. A system PostgreSQL 12 service and running EGFS instance were observed, but the live database was not inspected because authentication requires credentials not available to this audit.
- Docker is unavailable, so the optional Testcontainers test remains skipped. This is not a substitute for, or a gap in, the 14 passing native-PostgreSQL tests.
- Real HTTP/HTML/static assets were tested, but no visual browser/JavaScript execution session was performed.
- Validation used fresh synthetic test data, not a populated legacy migration. V3-to-V4 upgrade rehearsal on a populated database and reconciliation with actual Paradox exports remain open.
- Ubuntu, Nginx, systemd, HTTPS, backup and restore procedures are documented but not executed.

Items are removed from this register only with linked code, tests and evidence. Difficulty is not a reason for scope removal.
