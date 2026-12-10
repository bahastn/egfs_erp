# General-Ledger Journal Entry — Implementation Specification

## Scope

This specification covers the first evidenced general-ledger workflow: the accounting journal entry form (`TAccTransForm`, command 4). It implements a header with multiple detail lines, debit/credit balancing, group isolation, and audit logging. It deliberately does not implement posting to derived balances, currency conversion, or the more complex `TJornalDocumentsForm` (commands 11, 12) until this slice is verified.

## Evidence status

- **CONFIRMED_STATIC**: Recovered from `inventories/command_case_map.csv`, `inventories/forms.json`, `inventories/control_inventory.csv`, and pseudocode.
- **INFERRED**: A reasonable interpretation of static evidence that still requires runtime verification.
- **TARGET_DESIGN**: A deliberate choice for the EGFS-ERP implementation, not claimed as legacy behavior.

## Original form and command

| Item | Value |
|---|---|
| Command ID | 4 (CONFIRMED_STATIC) |
| Form class | `TAccTransForm` (CONFIRMED_STATIC) |
| Arabic caption | قيود المحاسبة (CONFIRMED_STATIC) |
| Detail table | `AccTransDetails.DB` (CONFIRMED_STATIC) |
| Header table | `AccTrans.DB` (CONFIRMED_STATIC) |

## Header fields

| Field | Evidence | Status | Target mapping |
|---|---|---|---|
| `JornalNo` | Bound to `JornalNo` edit, unique-key message "Duplicate Journal No." | CONFIRMED_STATIC | `journal_entry.journal_number`, unique per group |
| `Date` | Bound to `DateEdit` | CONFIRMED_STATIC | `journal_entry.entry_date` |
| `Time` | Bound to `TimeEdit` | CONFIRMED_STATIC | `journal_entry.entry_time` (optional) |
| `OtherDate` | Bound to `OtherDate` | CONFIRMED_STATIC | `journal_entry.other_date` (optional) |
| `HijriDate` | Bound to `HijriDate` | CONFIRMED_STATIC | `journal_entry.hijri_date` (optional) |
| `Currency` | Bound to `Currency` lookup | CONFIRMED_STATIC | `journal_entry.currency_code` (optional short code) |
| `Rate` | Bound to `Rate`, zero-rate warning exists | CONFIRMED_STATIC | `journal_entry.exchange_rate` (default 1) |
| `Description` | Bound to `Description` | CONFIRMED_STATIC | `journal_entry.description` |
| `Reference` | Bound to `Reference` | CONFIRMED_STATIC | `journal_entry.reference` |
| `ReferenceNo` | Bound to `ReferenceNo` | CONFIRMED_STATIC | `journal_entry.reference_number` |
| `Sanad` | Bound to `Sanad` | CONFIRMED_STATIC | `journal_entry.sanad_number` |
| `User` | Bound to `User` | CONFIRMED_STATIC | `journal_entry.created_by` (auto-filled) |
| `EditorFlag`, `Class1ID`, `Class2ID` | Bound but purpose unresolved | CONFIRMED_STATIC | Excluded from first slice; stored as nullable if added later |
| `Financer`, `Department`, `Budget` on header | Bound to header lookup boxes | CONFIRMED_STATIC | Not implemented in first slice; detail-level only |

## Detail-line fields

| Field | Evidence | Status | Target mapping |
|---|---|---|---|
| `RecNo` | Grid column, line sequence | CONFIRMED_STATIC | `journal_entry_line.line_number` (generated) |
| `AccountNo` | Grid column, lookup button | CONFIRMED_STATIC | `journal_entry_line.account_number` FK to `account` |
| `AccountName` | Grid column, read-only | CONFIRMED_STATIC | Display-only from `account.name` |
| `DBAmount` | Grid column | CONFIRMED_STATIC | `journal_entry_line.debit_amount` |
| `CRAmount` | Grid column | CONFIRMED_STATIC | `journal_entry_line.credit_amount` |
| `Description` | Grid column | CONFIRMED_STATIC | `journal_entry_line.description` |
| `Reference` | Grid column | CONFIRMED_STATIC | `journal_entry_line.reference` |
| `OtherDate` | Grid column | CONFIRMED_STATIC | `journal_entry_line.other_date` |
| `Budget` | Grid column | CONFIRMED_STATIC | Excluded from first slice |
| `Department` | Grid column | CONFIRMED_STATIC | Excluded from first slice |
| `Financer` | Grid column | CONFIRMED_STATIC | Excluded from first slice |
| `CurrencyName`, `Rate`, `AccAmount` | Grid columns | CONFIRMED_STATIC | Excluded from first slice; single currency assumed |

## Account and group relationships

- **CONFIRMED_STATIC**: `AccTrans` and `AccTransDetails` are per-group database files (`DatabaseName: GroupDatabase`).
- **TARGET_DESIGN**: The target schema adds `business_group_id` to `journal_entry` and enforces group isolation in all queries and service methods. An account line can only reference an `account` belonging to the same group.

## Debit/credit balancing

- **INFERRED**: A valid accounting journal requires total debits to equal total credits.
- **TARGET_DESIGN**: The service validates `sum(debit_amount) == sum(credit_amount)` with `BigDecimal` comparison (`compareTo`). Lines with both debit and credit non-zero are rejected. Empty journals (no lines) are rejected.

## Required validation

1. `JornalNo` is required and unique per group. (CONFIRMED_STATIC from duplicate-key message)
2. `entry_date` is required. (INFERRED from bound date field)
3. At least one detail line is required. (INFERRED)
4. Each line requires `account_number`. (INFERRED from grid binding)
5. Each line requires a non-zero debit or credit, but not both. (TARGET_DESIGN)
6. Total debits must equal total credits. (TARGET_DESIGN)
7. Referenced account must exist in the same group and be a detail account. (TARGET_DESIGN)
8. If `exchange_rate` is zero or null, default to 1 and allow saving (matches static zero-rate warning behavior, INFERRED).

## Add/review/post behavior

- **Add**: User creates a header, adds lines, and saves. The journal is persisted as `PENDING`.
- **Review**: List and detail views show saved journals with line totals.
- **Post**: A separate `POSTED` status is added to the schema. The first slice stores the status but does not generate ledger balance updates; actual balance posting is left unresolved until the slice is verified.
- **Delete**: Only `PENDING` journals can be deleted. (TARGET_DESIGN)

## Database transaction boundaries

- **TARGET_DESIGN**: Header and lines are inserted/updated inside a single `@Transactional` service method. If any validation fails or any line fails, the entire journal rolls back. A dedicated integration test will force a failure after partial insertion and assert the database remains unchanged.

## Permissions and auditing

- **TARGET_DESIGN**: Reuses existing `ACCOUNT_WRITE` authority for create/edit/delete and `ACCOUNT_READ` for list/details.
- **TARGET_DESIGN**: Each save and post action records an `AUDIT_EVENT` via `AuditService` with the journal number, group, and totals.

## Unresolved legacy behavior

The following are explicitly excluded from this slice because no clear static rule was recovered and no runtime observation is available:

- Actual balance posting to `account` debit/credit totals.
- Currency conversion and multi-currency line handling.
- Budget, department, and financer dimensions.
- Automatic journal numbering / next `JornalNo` generation.
- Hijri-date conversion rules.
- Approval, cancellation, and reversal workflows.
- Integration with source documents (`Sanad`, `ReferenceNo`).

## Target implementation files

```
src/main/java/com/egfs/erp/accounting/domain/JournalEntry.java
src/main/java/com/egfs/erp/accounting/domain/JournalEntryLine.java
src/main/java/com/egfs/erp/accounting/dto/JournalEntryForm.java
src/main/java/com/egfs/erp/accounting/dto/JournalEntryLineForm.java
src/main/java/com/egfs/erp/accounting/repository/JournalEntryRepository.java
src/main/java/com/egfs/erp/accounting/repository/JournalEntryLineRepository.java
src/main/java/com/egfs/erp/accounting/service/JournalEntryService.java
src/main/java/com/egfs/erp/accounting/web/JournalEntryController.java
src/main/resources/db/migration/V7__journal_entry.sql
src/main/resources/templates/accounting/journals/list.html
src/main/resources/templates/accounting/journals/form.html
src/main/resources/templates/accounting/journals/details.html
src/test/java/com/egfs/erp/accounting/service/JournalEntryServiceTest.java
src/test/java/com/egfs/erp/accounting/web/JournalEntryControllerIntegrationTest.java
```

## Acceptance tests

- Unbalanced journals are rejected.
- Balanced journals are accepted and persisted.
- Empty and invalid detail rows are rejected.
- Group isolation is enforced (user cannot read/write another group's journal).
- Posted totals are calculated correctly with `BigDecimal`.
- Database failures do not leave a partial journal.
- Unauthorized writes are denied.
