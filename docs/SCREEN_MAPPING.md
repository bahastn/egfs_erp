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

## Implemented screen slice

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

Only read-only search and review are implemented. Add, edit, delete, hierarchy mutation actions, dashboard additions, notes, graph actions, images, depreciation, distributions and all other original tabs/buttons remain open. The new search page is not represented as a complete equivalent of the original 447-object accounts form.

### TAccountsForm → account detail review

Target: `accounting/accounts/details.html` through `AccountDetailsController` and `AccountDetailsService`.

The page exposes the currently migrated identity, localized/English names, contact fields, parent/children, declared child count, view level, account/group-currency balances, estimated balances, remarks and last transaction dates. Links are scoped by both group and account number. Missing parents and cross-group account requests are not silently resolved.

This remains a partial detail page: employee, asset/depreciation, distributions, image, approval, notes and other original tabs are not yet reconstructed.

### TTreeSelectAccountForm → account hierarchy

Target: `accounting/accounts/tree.html` and `fragments/account_tree.html` through `AccountHierarchyController` and `AccountHierarchyService`.

`FatherNo` supplies parent links; null, zero and negative values follow the recovered `FatherNo < 1` root rule. Nodes display account identity, type, currency, declared child count and balances, with expand/collapse controls and links to account details. Children are ordered by account number.

Missing-parent accounts and cycle members are shown separately, with descendants retained. These integrity views are new defensive behavior, not claimed legacy UI. Selection callbacks, add-child, transaction commands, original keyboard shortcuts and hierarchy balance aggregation remain open.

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
