# Evidence-Driven Reconstruction Plan

## Status model

The machine-readable ledger is `traceability/reconstruction_tracking.csv`.

- `INVENTORIED`: the original resource is indexed, but its behavior has not been recovered.
- `INVESTIGATION_REQUIRED`: a concrete method, command, rule or runtime question needs further evidence.
- `PARTIALLY_UNDERSTOOD`: some handlers, fields or dependencies are recovered, but the workflow is incomplete.
- `IMPLEMENTATION_IN_PROGRESS`: an evidenced target slice is being built and is not yet a verified deliverable.
- `IMPLEMENTED`: target code exists and its scoped target tests pass.
- `VERIFIED`: separately recorded evidence verifies the claimed behavior. Rendering a page or passing target-only tests does not establish legacy runtime parity.
- `BLOCKED`: the next required evidence cannot be obtained with the currently available safe environment.

Every row separately records `legacy_runtime_parity`. Current target implementations remain `UNVERIFIED` for original runtime parity.

## Dependency system

`traceability/reconstruction_dependencies.json` and `reconstruction_edges.csv` link:

```text
Command → Form → Method
Form → Table
Command → Report candidate (explicitly inferred)
Report → Table
Method → Business rule → Report
```

The graph contains 8,586 nodes and 11,990 edges at this increment, including recovered method-call and method-table dependencies. Static edges do not prove runtime reachability. Indirect calls, unresolved bodies and missing runtime-created forms remain outside coverage.

Rebuild the matrices and tracking outputs:

```bash
python tools/generate_traceability.py C:/Castle/Asseal2005_RE_Analysis docs/traceability
python tools/build_reconstruction_tracking.py C:/Castle/Asseal2005_RE_Analysis docs/traceability
```

## Required investigation order

1. **Safe runtime baseline:** disposable Windows VM, synthetic copy, no external network, startup/login/menu/database observations without Frida.
2. **Native entry coverage:** seed all 4,988 RTTI functions; recover priority bodies incrementally; resolve bad or overlapping disassembly before trusting decompiler output.
3. **Configuration lifecycle:** GroupInfo open/post handlers, GroupSettings form lifecycle, NewGroup OK/create path and configuration-dependent consumers.
4. **Data and transaction rules:** table mappings, null/default semantics, validation, posting boundaries, locks, retries and failure recovery.
5. **Vertical business workflows:** only after their commands, methods, tables, calculations and reports are linked and understood.
6. **Golden verification:** compare target behavior and rendered output with controlled original observations; otherwise retain `UNVERIFIED` parity.

## Current highest-value dependency chains

### Startup and group opening

```text
Application entry 0xb33ab8
  → TMainForm startup / TDM.DMCreate
  → system/group database aliases
  → login and group selection
  → GroupInfo.AfterOpen
  → runtime menu/permissions and command dispatcher
```

Priority addresses: `TDM.DMCreate@0xaf60b0`, `TMainForm.FormCreate@0x9de148`, `TMainForm.FormShow@0x9e3540`, `TMainForm.OpenGroupButtonClick@0x9e7248`, `TDM.GroupInfoAfterOpen@0xaf8c9c`.

V7 additionally maps `TSelectGroupForm` construction and path discovery, `FUN_00af73f8` path/check/repair initialization, `FUN_00a80fbc` 34-table opening, NewGroup `Group.N` destination selection, 34 wildcard copy operations plus GroupInfo, and GroupInfo conditional backfill. Full static sequences and Evidence IDs are in `group_lifecycle_review.json`; the current web row-insert/group-ID selection remains a different, partial workflow.

V8 host assessment preserves runtime as `BLOCKED`: the host cannot create a nested disposable VM, and no alternate guest is available (`runtime_vm_feasibility_v8.json`). Static fallback recovered 104 prioritized methods, 101 with pseudocode and three assembly-only. `MainForm.FormShow` and `0x9ac8d4` are partial: the seven `EmptyTempFiles` copy operations are mapped, but alternate control-flow paths and the authentication decision remain unresolved. Configuration initialization and main-window construction are linked in `startup_lifecycle_review_v8.json`. The exact comparison checklist is in `Asseal2005_RE_Analysis/RUNTIME_INSPECTION_CHECKLIST.md`. `LEGACY_COMPATIBILITY.md` limits the new compatibility layer to the six-field GroupInfo synchronization and excludes all unresolved startup/lifecycle behavior.

### Group configuration

```text
TGroupSettingsForm.DataSource → DM.GroupInfo
  → 227 GroupInfo fields / 216 data-aware bound fields
  → GroupSettings lifecycle and field-specific handlers
  → dependent BalanceSheet/RecreateAccTrans and other workflows
  → GroupInfo.AfterPost and configuration-dependent reports
```

Only the general-information target slice is implemented. No template value is treated as a universal default.

### Priority BeforePost methods

- `TMultiMoneyIOForm.QueryBeforePost@0x933ad4`
- `TCashTransactionsForm.QueryBeforePost@0x939e88`
- `TDeliveryNotesForm.QueryBeforePost@0x94a740`

Their validation and side effects must be understood before implementing corresponding posting workflows. Recovered assembly is not automatically a complete business rule. All three now have assembly but fail decompilation with explicit overlapping-instruction diagnostics; those regions require corrected listing analysis rather than payload-limit increases.

The handlers share these resolved callees: `0x4056e4`, `0x49f2f4`, `0x49f314`, `0x4a0984`, `0x57d020`, `0xa7d360`, `0xb0b334`, `0xb18490`. V7 recovered all eight with individual Evidence IDs in `beforepost_shared_callee_review.json`. Four private-listing repair attempts still left all three handlers assembly-only; independent statuses, out-of-image call evidence and repair limitations are in `beforepost_handler_recovery_review.json`. Their complete validation rules remain unresolved.

## Evidence preservation

New recovery outputs are separate from the original baseline. Original binaries, Paradox files and existing Evidence are not modified. Analysis-seeded names are RTTI-derived analyst assertions, not Ghidra discoveries. Each newly recovered body retains its REA Evidence ID, limitations and coverage boundary.
