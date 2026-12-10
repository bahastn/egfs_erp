# Screen Mapping

The complete screen inventory is `traceability/forms.csv`. It contains all 407 embedded form/data-module resources, including library and secondary resources. No form is omitted because it is administrative, hidden, difficult or not yet understood.

## Columns and traceability chain

Each row follows:

```text
resource + original class + original event handlers + original tables
  → inferred/confirmed module + command IDs
  → Java controller + service method/class + entity
  → Thymeleaf template + implementation status
```

`resource_role` distinguishes application-linked forms, application data modules and library-or-unassigned resources. `module_basis` records whether ownership comes from resource/VMT evidence or naming inference. Empty target fields mean not implemented, not out of scope.

Detailed controls and bindings remain in the read-only source files `control_inventory.csv`, `forms.json` and `operation_handler_map.csv`. The generated form matrix preserves the event-handler names and form-level table evidence needed to reconstruct each screen.

## Implemented screen slices

### TNewGroupForm / TSelectGroupForm → business-group configuration

Target: `configuration/groups/list.html` and `configuration/groups/form.html` through `BusinessGroupController` and `BusinessGroupService`.

The recovered empty-group option and group list/search/select controls have a working web slice. Administrators can create a user-supplied empty group, search/list groups with account counts, select one on the dashboard, edit its code/name/base-currency code and delete it only when it has no accounts. V7 also renders the original selector's secondary-name and financial-period values. No demo group or configuration row is seeded.

`TGroupSettingsForm` additionally maps the evidenced general-information controls: original group ID, secondary name, addresses/contact fields, financial-period fields, tax identifiers/percentages and group/document currency codes. V6 stores them as nullable target fields. No initialization default or date/percentage rule is inferred.

The original destination paths, 34-table file initialization/opening sequence, example/backup/external-system choices and copy-from-group checkboxes are not implemented because their complete PostgreSQL migration semantics are not recovered. All 34 source families and copy operations are now inventoried in `new_group_emptydatafiles.json`; every source table declares zero records. The 227-field `GroupInfo.DB` settings table is not fully represented by this identity slice.

### TMainForm → selected-group information card

Target: `dashboard.html` through `DashboardController` and `GroupInfoCompatibilityService`.

V8 represents only the six values copied by `TDM.GroupInfoAfterOpen` and `FUN_009e8ee4`: original group ID, name, secondary name, both addresses and PO box. The compatibility adapter has no controller or Thymeleaf dependency, preserves nulls and is covered by direct service tests and native PostgreSQL real-HTTP rendering. `MainForm.FormShow` remains partial, and its alternate branch, seven startup temporary-table copies, runtime-created menus and command dispatch are not represented as reconstructed web behavior.

### TAccountsForm → account create/edit/delete

Target: `accounting/accounts/form.html` through `AccountManagementController` and `AccountManagementService`.

The form exposes the 31 currently migrated source fields while preserving posted debit/credit totals and transaction dates. Create, edit, childless delete and add-child navigation are protected by `ACCOUNT_WRITE` and CSRF and audited. Validation covers field constraints, per-group duplicate numbers, same-group parents, self-references and new cycles. Account numbers are immutable during edit to avoid an unverified implicit renumbering workflow.

This is not a claim that the original 447-object form is complete. Employee, asset/depreciation, distribution, image, approval, notes, transaction drill-through and other tabs/actions remain open.

### TAccountsForm / TAccZoomForm → account search

Target: `accounting/accounts/search.html` through `AccountSearchController`.

Recovered search modes:

1. Account name.
2. Account number.
3. English name.
4. Phone number.
5. Work/tax number (`WorkVATNo`).
6. Address.

Recovered sort choices include account name, account number and English name. The new page adds bounded pagination and preserves allow-listed sorting. Results include localized/English names, account type, currency, balances and last transaction dates where data exists.

Search/review plus the separate current-field create/edit/delete slice are implemented. Dashboard additions, notes, graph actions, images, depreciation, distributions and all other original tabs/buttons remain open. The new pages are not represented as a complete equivalent of the original 447-object accounts form.

### TAccountsForm → account detail review

Target: `accounting/accounts/details.html` through `AccountDetailsController` and `AccountDetailsService`.

The page exposes the currently migrated identity, localized/English names, contact fields, parent/children, declared child count, view level, account/group-currency balances, estimated balances, remarks and last transaction dates. Links are scoped by both group and account number. Missing parents and cross-group account requests are not silently resolved.

This remains a partial detail page: employee, asset/depreciation, distributions, image, approval, notes and other original tabs are not yet reconstructed.

### TTreeSelectAccountForm → account hierarchy

Target: `accounting/accounts/tree.html` and `fragments/account_tree.html` through `AccountHierarchyController` and `AccountHierarchyService`.

`FatherNo` supplies parent links; null, zero and negative values follow the recovered `FatherNo < 1` root rule. Nodes display account identity, type, currency, declared child count and balances, with expand/collapse controls and links to account details. Children are ordered by account number.

Missing-parent accounts and cycle members are shown separately, with descendants retained. These integrity views are new defensive behavior, not claimed legacy UI. Add-child navigation opens the validated account form. Selection callbacks, transaction commands, original keyboard shortcuts and hierarchy balance aggregation remain open.

## Screen reconstruction checklist

For each future row:

- Recover the full object tree, captions, data fields, visibility and enabled state.
- Link every button/event to its RTTI address and pseudocode where available.
- Identify reads/writes, master/detail links, calculations, navigation and permission gates.
- Specify empty, validation, denied and read-only states.
- Implement page/components and service use cases.
- Test normal and failure workflows through MVC.
- Record runtime comparison as complete or still blocked.

Runtime-created screens are not covered by the 407-resource total and remain an open investigation item.
