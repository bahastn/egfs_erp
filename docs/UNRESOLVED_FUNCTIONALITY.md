# Unresolved Functionality

This register is deliberately broad. The account search, detail and hierarchy read-only slices and modern application foundation are implemented and tested. No original business module is fully reconstructed.

## Investigation blockers

1. Normal legacy runtime behavior has not been observed. The only runtime attempt stopped with an instrumentation-related `EPrivilege` before the main UI.
2. Configuration-dependent/runtime-created screens and commands remain unknown.
3. 3,788 rows currently carry `rtti-confirmed-ghidra-function-unavailable` in the combined inventory; the addendum says seed creation succeeded but full auto-analysis exhausted Java heap.
4. Three previously null pseudocode results are `TMultiMoneyIOForm.QueryBeforePost`, `TCashTransactionsForm.QueryBeforePost` and `TDeliveryNotesForm.QueryBeforePost`.
5. Indirect calls, exception handlers and truncated value-flow limit dispatcher/method conclusions.
6. Declarative foreign keys/actions, views, stored procedures and external constraints remain unknown.
7. Exact Delphi/third-party versions and some runtime dependency behavior remain unresolved.
8. Companion executable internals are outside the main executable analysis.

## Feature completeness

- Forms: 407/407 inventoried; 0 fully reconstructed. Three account resources have partial read-only representations.
- Methods: 24,283/24,283 indexed; only account-search/balance-related methods have been reviewed for the current slices. All original workflows remain otherwise unimplemented.
- Tables: 123/123 indexed; one account read model partially implemented; 122 physical tables lack target entities/migrations.
- Reports: 589/589 indexed; 0 reconstructed or output-verified.
- Commands: all 335 remain in scope. Legacy permission tuples and complete dispatcher semantics are unresolved.
- Data migration: separate Paradox CLI, staging, quarantine and reconciliation remain to be built.
- POS/companions/integrations: protocols, transactions, security and failure recovery are not implemented.

## Account slice limitations

The account pages do not yet implement original account add/edit/delete, add-child or other hierarchy commands, notes, images, contacts, distributions, depreciation, employee fields, approval, dashboard additions, graphs, other-currency actions, transaction drill-through, printing or original shortcut behavior. Read-only parent/child review and expand/collapse navigation are implemented.

Orphan and circular `FatherNo` relationships are displayed as data-quality issues. They are not automatically repaired. Hierarchy balance aggregation is not implemented because the current evidence does not establish complete runtime aggregation behavior.

The displayed balance algebra is supported by report script and pseudocode evidence, but original extended-precision/floating-point rounding and runtime calculated-field behavior still require golden comparison. Account type/currency codes are displayed numerically until lookup migration is implemented.

Pagination and modern permission checks are new technical behavior and must not be mistaken for recovered legacy rules.

## Database and business rules still open

- Exact required/default values, nullability and validation messages per form.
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
- Java 21 was obtained locally as Temurin 21.0.13.1 under `.tooling`; the final `clean verify` passed 44 tests with no failures/errors.
- Native PostgreSQL 16.16 validation passed for V1–V4, all current Accounts services and real HTTP workflows. A persistent system PostgreSQL service is not installed; the tests use fresh isolated databases instead.
- Docker is unavailable, so the optional Testcontainers test remains skipped. This is not a substitute for, or a gap in, the 12 passing native-PostgreSQL tests.
- Real HTTP/HTML/static assets were tested, but no visual browser/JavaScript execution session was performed.
- Validation used fresh synthetic test data, not a populated legacy migration. V3-to-V4 upgrade rehearsal on a populated database and reconciliation with actual Paradox exports remain open.
- Ubuntu, Nginx, systemd, HTTPS, backup and restore procedures are documented but not executed.

Items are removed from this register only with linked code, tests and evidence. Difficulty is not a reason for scope removal.
