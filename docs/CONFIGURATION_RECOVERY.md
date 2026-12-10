# GroupInfo Configuration Recovery

## Recovered physical evidence

The selected `System/GroupInfo.DB` has SHA-256 `22f2eaa258f65b54a55a16bb86e732ee4f04ce15b6e9dc6ec50701757678e513`.

- 227 fields and a 2,228-byte fixed record.
- One declared and one decoded record.
- Paradox file type 2 (table without primary index), version ID 12.
- No declarative primary key or reference-integrity flag in this file.
- 216 fields have direct data-aware bindings recovered from the original forms.
- Full field definitions, bindings, record values, null sentinels and limitations are generated in `C:\Castle\Asseal2005_RE_Analysis\inventories\groupinfo_configuration_evidence.json`.

Generate it with:

```bash
python tools/build_groupinfo_evidence.py \
  C:/Castle/Asseal2005/System/GroupInfo.DB \
  inventories/control_inventory.csv \
  inventories/groupinfo_configuration_evidence.json \
  C:/Castle/Asseal2005/System/EmptyDataFiles/GroupInfo.DB
```

The decoder source is existing `decode_metadata_tables.py`; the evidence generator does not execute the original application.

## Forms and read/write associations

`TGroupSettingsForm/DataSource` declares `DataSet=DM.GroupInfo`. Its general-information tab contains direct `TDBEdit`/`TDBLookupComboBox` bindings for:

- `GroupID`, `Name`, `SubName`, `Address1`, `Address2`, `POBox`, `Phone`, `Fax`, `EmailAddress`.
- `VATID`, `PayRollID`, `ITFileNo`, `VATPercent`, `ITDedeuctAmount`, `TAXDepartment`, `Currency`, `DefaultCurrency`.
- `PeriodDescription`, `PeriodStartingDate`, `PeriodEndingDate`.

This establishes original editable associations. It does not by itself establish required fields, allowed ranges, date ordering, transaction boundaries or runtime defaults.

Other observed consumers are `TBalanceSheetForm` (31 field bindings) and `TRecreateAccTransForm` (one binding). These dependencies must be reviewed before changing configuration semantics.

Fields without direct data-aware bindings in the current control inventory:

```text
DataVersionNo, SellingPricePercent, Class1ID, Class2ID,
AutoBackupOption, AutoBackupWeekDayFlag, LastPeriodPath,
AdditionalCostOption, Department, Financer, Budget
```

They may be runtime-created, indirectly accessed or otherwise controlled; their absence from data-aware controls is not evidence of removal or non-use.

## Template versus system record

The supplied `EmptyDataFiles/GroupInfo.DB` and `System/GroupInfo.DB` records share most decoded values. Excluding the withheld Password field, only two differences were decoded:

- `DataVersionNo`: 2014 in the empty template and 2018 in the system record.
- `AddDeductMode`: the Short null sentinel in the empty template and 300 in the system record.

The template contains observed values including `Currency=1000`, three `AgingPeriod` values of 30 and `UseUsersActivities=true`. These are template contents only. They are not inserted into PostgreSQL and are not claimed as runtime-created group defaults.

## Current target implementation

V6 adds nullable target columns for the evidenced general-information fields. `BusinessGroupForm` and the existing group create/edit workflow expose those fields without defaults. PostgreSQL `DOUBLE PRECISION` is used for the original eight-byte Paradox Number percentages rather than inventing a decimal scale.

Target tests cover text, identifiers, dates, percentages and null preservation. The slice is `IMPLEMENTED`; original runtime parity remains `UNVERIFIED`. The other GroupInfo tabs, account defaults, initialization, validation, backup, import/restore and configuration-dependent workflows remain open.

## Next required recovery

Priority native handlers are:

- `TDM.GroupInfoAfterOpen@0xaf8c9c`
- `TDM.GroupInfoAfterPost@0xaf8cb8`
- `TGroupSettingsForm.FormCreate@0x8db9b0`
- `TGroupSettingsForm.FormShow@0x8dbdb0`
- `TGroupSettingsForm.ContinueBtnClick@0x8dcd8c`
- `TNewGroupForm.FormCreate@0x8e8a40`
- `TNewGroupForm.OkBtnClick@0x8ea09c`

Recovered output must be reviewed for field writes, validation, initialization, path operations, imports and command execution before further implementation.

## First handler review

The persistent seeded session produced pseudocode for GroupInfo open/post, GroupSettings create/show/continue, MainForm group opening and NewGroup create/OK handlers. Evidence and per-method limitations are in `incremental_priority_recovery.json` and `incremental_recovery_summary.json`.

- `GroupInfoAfterOpen` calls `FUN_0049fdd0` and the unresolved `FUN_009e8ee4`.
- `GroupInfoAfterPost` calls unresolved `FUN_00a8c960` before `FUN_009e8ee4`. The handlers themselves contain no visible field-by-field assignment, so no default rule is inferred.
- `GroupSettingsForm.FormCreate` builds/filters configuration choices from dataset contents and command IDs, confirming configuration-dependent UI construction; the resulting runtime screen list is not yet observed.
- `GroupSettingsForm.FormShow` selects `System Settings`, `New Group` or `Group settings` captions and changes control availability according to global state. The global states and permission meanings remain unresolved.
- `GroupSettingsForm.ContinueBtnClick` calls `FUN_008dcc04` before its save/update path. That validator and lock-editing validation remain dependencies.
- `TNewGroupForm.OkBtnClick` iterates 34 entries associated with `EmptyDataFiles\` and then handles `GroupInfo` before optional example/copy/import branches. The target's group row creation is therefore only a partial target workflow, not legacy filesystem initialization parity.
- `TMainForm.OpenGroupButtonClick` constructs the group selector and passes selected path values into the data module. Actual path resolution and login/startup ordering still require dependency review and safe runtime observation.

These findings expand the investigation queue; they do not close the corresponding runtime or configuration items.

## Dependency handler review

The second seeded session recovered pseudocode for all 13 selected dependency methods. Evidence is in `incremental_configuration_dependencies.json`.

- `FUN_008dcc04` contains a group-user validation error, `Error in users allowed to enter the current group!`, with a call to `FUN_009acef0` and focus/error UI behavior. The underlying user/group permission tuple and the caller's reconstructed return condition remain unresolved; no permission rule was added to EGFS-ERP.
- `LockEditingGroupBoxExit` contains `The two passwords are not identical`, but its reconstructed condition uses a constant and omits the string-comparison result. The assembly/decompiler discrepancy must be corrected before implementing that validation.
- `FUN_009e8ee4` copies five values from data-module fields to main-form fields, confirming a configuration-to-main-window synchronization path.
- `FUN_00a8c960` performs command/state-dependent updates and application refresh calls. Exact command meanings remain unresolved.
- Group restoration helpers reference `BackData.zip`, `_Books.DB` and ZIP progress handling. Backup format compatibility, validation, failure recovery and transaction safety remain unimplemented.
- Group search helpers contain re-search confirmation, `No group found` and progress UI paths. Filesystem discovery and external-system import remain outside the PostgreSQL group selector.

The implementation register remains unchanged for these workflows: recovered code is not equivalent to verified runtime behavior.

## V7 lifecycle recovery

Detailed static findings and Evidence IDs are consolidated in `C:\Castle\Asseal2005_RE_Analysis\evidence\group_lifecycle_review.json`. These findings improve static coverage; they do not establish runtime parity.

### Destination and 34-file initialization

`FUN_008e915c@0x8e915c` tests `Group.1` through `Group.100000` and chooses the first candidate for which `FUN_00b20310` returns 4, its default no-object-found result. `FUN_00b29db8@0xb29db8` accepts a directory or attempts folder creation and displays `Unable to create folder:` on failure. Its byte result is checked by NewGroup.

The pointer table referenced by `TNewGroupForm.OkBtnClick@0x8ea09c` resolves to 34 logical table names in a fixed order. The reproducible inventory is:

- `inventories/new_group_emptydatafiles_inventory.csv`
- `evidence/new_group_emptydatafiles.json`
- Generator: `tools/build_new_group_emptydatafiles_inventory.py`

For every entry it records the pointer/string address, source expression, destination, physical DB/index/blob sidecars and hashes, record count, condition and following operation. The 34 families have 161 matching sidecars; every supplied source table declares zero records. GroupInfo is copied separately afterward and its template declares one record.

`FUN_00b1fa00@0xb1fa00` enumerates non-directory wildcard matches. `FUN_00b1f9f0@0xb1f9f0` delegates each file to `FUN_00b1f7f8@0xb1f7f8`, which opens the source, creates the destination and copies content, with explicit open/create error messages. The wildcard loop stops on a copy failure, but NewGroup ignores its result for each of the 34 entries and GroupInfo. Later operations therefore continue; no atomic rollback is established. The buffered-copy inner routine and complete overwrite/timestamp behavior remain open.

After the 34 entries and GroupInfo, the handler sets the Tips database path and closes GroupInfo before evaluating the example, copy-from-group, backup and external-system branches. These optional branches are not silently treated as part of empty-group creation.

### Selector to database opening

- `TMainForm.OpenGroupButtonClick@0x9e7248` creates the selector and passes its two path components and a separate flag to `FUN_00af73f8@0xaf73f8`.
- `FUN_008eece8@0x8eece8` confirms path entry, `GroupsList.DB` caching and directory/subfolder discovery rather than a database-only selector.
- `FUN_00af73f8@0xaf73f8` constructs the full path, establishes path globals, conditionally performs check/repair operations, opens GroupInfo, sets index names and invokes `FUN_00a80fbc@0xa80fbc`.
- `FUN_00a80fbc@0xa80fbc` iterates the same 34 tables and opens or closes their datasets according to current state and flag/bitmask conditions.
- `FUN_00b0ff84@0xb0ff84` sets `DriverName=STANDARD` and `PATH=<selected path>` before connecting the relevant database object.
- GroupInfo AfterOpen synchronizes `GroupID`, `Name`, `SubName`, `Address1`, `Address2` and `POBox` into main-form fields. AfterPost performs application/configuration updates before the same synchronization.

`FUN_00a8abd4@0xa8abd4` is a separate flag-controlled GroupInfo open/backfill path. It can assign selected template values only when its current/template field conditions hold. This is not evidence for applying all template values as unconditional defaults when creating a web group.

### GroupSettings validation

Assembly review corrects two decompiler omissions:

- `FUN_008dcc04@0x8dcc04` returns an error flag in AL. Its error path sets BL=1, displays `Error in users allowed to enter the current group!`, and returns that flag through the cleanup tail. Continue aborts when it is set.
- The password comparison has a real conditional branch. A mismatch while either password control is active calls `LockEditingGroupBoxExit` and aborts Continue before subsequent updates and the modal-result assignment. The earlier constant-condition pseudocode was not implemented.

`FUN_009ace18@0x9ace18` returns true for a null selection, applies inclusion for mode 1 and exclusion for mode 2, and can apply a second inclusion/exclusion test. The semantic names of these strings and modes remain unknown. This does not recover a legacy role hierarchy or authorize a new web permission rule.

### Legacy versus current target

The original action validates/creates a destination folder and copies a family of Paradox files. EGFS-ERP instead inserts one transactional `business_group` row and an audit event. The original selector uses paths, caching and filesystem discovery; the web selector queries PostgreSQL. Original opening includes path construction, optional repair, GroupInfo synchronization, index setup and the 34-table open loop; web opening selects account rows by group ID. These differences remain explicit in the unresolved register.

V7 adds only the evidenced secondary-name and financial-period columns to the existing group list. `ManagementWorkflowIntegrationTest` and `PostgreSqlHttpIntegrationTest` assert their rendering, including a real PostgreSQL 16.16 HTTP workflow. This bounded selector slice is `IMPLEMENTED`, not runtime `VERIFIED`. No placeholder tables, configuration seeds, arbitrary defaults or legacy permission mappings were added.

## V8 startup and compatibility boundary

`evidence/startup_lifecycle_review_v8.json` records the recovered application-entry sequence. `FUN_00a645cc@0xa645cc` performs configuration initialization before application/main/data-module construction. On the new-instance path it selects or copies `Asseal.ASI` from `Default.ASI`, reads system/network/group settings, validates paths and conditionally invokes country selection. These are recovered configuration inputs, not defaults to copy into EGFS-ERP.

Authentication displays `Checking user` and evaluates `FUN_009ac8d4@0x9ac8d4` before the main form is shown. `TLoginDialog.FormShow` only positions its dialog. `TPasswordDialog.OKButtonClick` appends the entered value to a list/component and does not independently validate a user. The actual acceptance, denial and cancellation behavior still requires the login dependency and safe runtime observation.

Private default-style decompilation recovered `MainForm.FormShow` only partially. Its recovered continuation includes seven `EmptyTempFiles` operations for `AccTransDetails`, `BudgetsDetails`, `Cheques`, `InvoicesDetails`, `JornalDocumentsDetails`, `QuotationsDetails` and `StockTransDetails`. `evidence/mainform_startup_inventory_v8.json` records their 14 empty DB/PX source files. The alternate branch at `0x9e3e0e` remains unresolved. These startup copies are distinct from NewGroup's 34 `EmptyDataFiles` families.

`LEGACY_COMPATIBILITY.md` defines the target boundary. `GroupInfoCompatibilityService` contains only the six-value synchronization evidenced by GroupInfo AfterOpen and `FUN_009e8ee4`; the controller and template handle HTTP/presentation separately. No authentication rule, configuration default, startup copy operation, unresolved BeforePost rule or permission mapping is included in that layer.
