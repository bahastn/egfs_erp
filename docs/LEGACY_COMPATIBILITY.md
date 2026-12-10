# Legacy Compatibility Layer

## Boundary

The compatibility layer contains only behavior supported by identified original evidence. Spring MVC controllers remain responsible for HTTP requests, authorization, validation and redirects; Thymeleaf remains responsible for presentation. The layer does not expose generic “legacy” wrappers for unresolved methods and does not convert static recovery into runtime verification.

## Implemented slice: GroupInfo synchronization

`com.egfs.erp.legacy.group.GroupInfoCompatibilityService.synchronizeFromGroupInfo` implements the six-value synchronization recovered from:

- `TDM.GroupInfoAfterOpen@0xaf8c9c`, Evidence `ev_e0b693779255d0faab626bea24e19f7048a3b46c59f52fae08d7bca7fd8d95fe`.
- `FUN_009e8ee4@0x9e8ee4`, Evidence `ev_929cc1bbe80808713859108e5fadf1b8232cfb5092fefadaed595951da222377`.

The returned view contains only:

1. Original group ID (`GroupID`, nullable).
2. Group name.
3. Secondary group name.
4. Address line 1.
5. Address line 2.
6. Post office box.

`DashboardController` calls the adapter only after a group is selected and adds the view to the model. `dashboard.html` renders available values and hides missing optional values. No default, date/percentage rule, permission, filesystem path or database relationship is introduced.

Tests:

- `GroupInfoCompatibilityServiceTest` verifies exact field mapping and null preservation.
- `PostgreSqlHttpIntegrationTest` creates a group with recovered values and verifies the selected-group card over real HTTP against native PostgreSQL 16.16.
- Existing management, login, authorization, dashboard, account and traceability tests remain in force.

This slice is `IMPLEMENTED`; original runtime parity remains `UNVERIFIED` until the VM checklist compares all six displayed values with the original main window.

## Explicit exclusions

- The three unresolved `QueryBeforePost` handlers and all posting rules.
- Legacy user/group permission tuples and GroupSettings password storage/migration.
- The 34-file creation/opening lifecycle, seven startup temporary-table copies and their failure semantics.
- GroupInfo template defaults and conditional backfill outside the six-value mapping.
- `MainForm.FormShow`'s truncated branch, dynamic menus, command dispatch and runtime-created forms.

No class or route is added for these exclusions. In particular, `GroupInfoCompatibilityService` is not presented as a complete group-lifecycle implementation.

## Future admission rule

A compatibility component may be added only with its original component/address, recovered condition and side effect, target implementation location, automated target test and a separate runtime-comparison requirement. Existing account-balance/search behavior can be moved behind this boundary incrementally, but renaming current services without new evidence or a behavior need would add no reconstruction value.
