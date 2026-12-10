from __future__ import annotations

import argparse
import csv
import hashlib
import json
import re
from collections import Counter, defaultdict
from pathlib import Path

MODULES = {
    "M01": "Chart of Accounts",
    "M02": "General Ledger and Journals",
    "M03": "Financial Statements and Closing",
    "M04": "Budgets, Cost Centers and Assets",
    "M05": "Inventory and Item Catalog",
    "M06": "Manufacturing and Inventory Valuation",
    "M07": "Sales and Receivables",
    "M08": "Purchasing and Payables",
    "M09": "Delivery, Quotations and Orders",
    "M10": "Cash and Treasury",
    "M11": "Banking and Cheques",
    "M12": "Currencies and Multi-currency",
    "M13": "Payroll and Employees",
    "M14": "Tax, VAT and Customs",
    "M15": "POS and Cash Register",
    "M16": "CRM, Contacts and Notes",
    "M17": "Reporting and Dashboards",
    "M18": "Security and User Administration",
    "M19": "System and Group Configuration",
    "M20": "Data Migration, Maintenance and Auditing",
    "M21": "Integration and Companion Applications",
    "M22": "Shared UI and Component-library Resources",
    "M23": "Native Runtime, RTL and External Imports",
    "M24": "Business Partners: Customers, Vendors and Employees",
    "M25": "Shared Invoicing and Document Templates",
}

FORM_RULES = [
    ("M15", ("CashRegister", "OldCashRegister", "POSManagement")),
    ("M14", ("VAT", "ITAddDeduct", "ImportCost", "ImportStatments")),
    ("M13", ("Salar",)),
    ("M11", ("Cheque", "Bank")),
    ("M12", ("Currency", "OtherCurrency", "EquateBalance")),
    ("M25", ("Invoices", "ServicesForm", "Templet", "Cancelation")),
    ("M24", ("Dealer",)),
    ("M10", ("MoneyIO", "CashTransactions", "DBCRNotes", "PointsBalance")),
    ("M06", ("Production", "ItemsValues", "StockReview")),
    ("M09", ("DeliveryNote", "Quotation", "ItemOrder", "AutoDelivery")),
    ("M04", ("Budget", "Department", "Financer", "Assets")),
    ("M03", ("BalanceSheet", "CloseBalance")),
    ("M02", ("AccTrans", "Jornal", "PostTransactions", "ReviewTransactions", "MergeTransactions", "ReallocateExpense")),
    ("M01", ("Account", "AccDetail", "AccGraph", "AccMultiMoney", "AccSelect", "AccStock", "AccZoom", "RenumberCharts", "TreeSelectAccount")),
    ("M05", ("Item", "Store", "StockTrans", "StockDetail", "FillExpired")),
    ("M07", ("Customer",)),
    ("M08", ("Vendor", "Vender")),
    ("M16", ("Contact", "Notes", "Messenger")),
    ("M18", ("User", "Password", "Login", "ChangeUser", "CriticalCommand")),
    ("M20", ("Auditing", "Doctor", "CopyData", "DBIndex", "SQLIndex", "SQLReview", "Recreate", "Renumber", "CheckOldFolders", "ErrorsLog", "HistoryView", "ImportExport", "ImportGrid")),
    ("M19", ("Settings", "NewGroup", "SelectGroup", "SelectExternalGroup", "ConfirmGroup", "OnOpenGroup", "GroupsList", "UploadDownload", "Templet", "MainForm")),
    ("M17", ("Report", "Graph", "Chart", "QR", "DocPrint")),
    ("M21", ("Dialer", "CurrencyDownload")),
    ("M22", ("Calculator", "Calendar", "Keyboard", "NumPad", "PleaseWait", "Welcome", "About", "AvailableIn", "ClockShape", "Dialog", "EditButton", "Editor", "GenerateBarcode", "GetBarcode", "GetTextSearch", "Lookup", "MasterDetail", "SelectDate", "SelectHijri", "Selection", "SelectPath", "SelectRecords", "Standard", "SubSearch", "TableFindSubstring", "TreeSelectGroup", "YearCalendar", "DM", "DesignSelection")),
]

TABLE_RULES = [
    ("M15", ("cr", "cashregister", "pos")),
    ("M14", ("vat", "itadd", "import")),
    ("M11", ("cheque", "bank")),
    ("M12", ("curr", "currency")),
    ("M04", ("budget", "department", "financer", "asset")),
    ("M13", ("salar",)),
    ("M09", ("delivery", "quotation", "order")),
    ("M25", ("invoice", "templet")),
    ("M24", ("dealer",)),
    ("M06", ("equation",)),
    ("M02", ("acctrans", "jornal",)),
    ("M01", ("account", "accdistribute", "acc")),
    ("M05", ("item", "stock", "store", "partno", "serial")),
    ("M16", ("contact", "note", "tips")),
    ("M18", ("user", "privilege", "command")),
    ("M17", ("report", "graph", "total")),
    ("M20", ("history", "lock", "error")),
    ("M19", ("group", "system", "lookup", "combo", "mainmenu", "image")),
]

REPORT_NAMED_RULES = [
    ("M15", ("cashregister", "crinvoice", "crold", "pos")),
    ("M14", ("vat", "incometax", "itadd", "import")),
    ("M13", ("salar", "employee")),
    ("M11", ("cheque", "bank")),
    ("M12", ("currenc",)),
    ("M09", ("delivery", "quotation", "order")),
    ("M10", ("money", "cash", "receipt", "payment")),
    ("M07", ("customer", "sales")),
    ("M08", ("vendor", "vender", "purchase")),
    ("M16", ("contact", "note")),
    ("M18", ("user", "privilege")),
    ("M05", ("item", "stock", "store")),
    ("M01", ("account", "ledger", "trialbalance")),
]


def read_csv(path: Path) -> list[dict[str, str]]:
    with path.open(encoding="utf-8-sig", newline="") as handle:
        return list(csv.DictReader(handle))


def write_csv(path: Path, fieldnames: list[str], rows: list[dict[str, object]]) -> None:
    path.parent.mkdir(parents=True, exist_ok=True)
    with path.open("w", encoding="utf-8", newline="") as handle:
        writer = csv.DictWriter(handle, fieldnames=fieldnames)
        writer.writeheader()
        writer.writerows(rows)


def snake_case(value: str) -> str:
    value = re.sub(r"\.(db|DB)$", "", value)
    value = re.sub(r"([a-z0-9])([A-Z])", r"\1_\2", value)
    value = re.sub(r"[^A-Za-z0-9]+", "_", value)
    return value.strip("_").lower()


def match_rules(value: str, rules: list[tuple[str, tuple[str, ...]]], default: str) -> str:
    lowered = value.lower()
    for module, needles in rules:
        if any(needle.lower() in lowered for needle in needles):
            return module
    return default


def form_module(class_name: str, role: str) -> tuple[str, str]:
    if role == "library-or-unassigned":
        return "M22", "resource-role-confirmed; module assignment inferred"
    module = match_rules(class_name, FORM_RULES, "M19")
    return module, "class/caption-based inference" if role != "application-data-module" else "data-module role confirmed; assignment inferred"


def table_module(path: str, table: str) -> str:
    return match_rules(f"{Path(path).stem} {table}", TABLE_RULES, "M19")


def report_module(path: str, caption: str, tables: set[str]) -> tuple[str, str]:
    stem = Path(path).stem
    named = match_rules(f"{stem} {caption} {' '.join(sorted(tables))}", REPORT_NAMED_RULES, "")
    if named:
        return named, "inferred from report name, caption and datasets"
    if stem.isdigit():
        number = int(stem)
        ranges = [
            (1, 9, "M01"), (10, 99, "M03"), (100, 149, "M05"),
            (150, 176, "M05"), (177, 179, "M06"), (180, 249, "M05"),
            (250, 304, "M07"), (305, 309, "M14"), (310, 329, "M09"),
            (330, 334, "M05"), (335, 339, "M18"), (340, 363, "M11"),
            (364, 369, "M14"), (370, 379, "M14"), (380, 394, "M10"),
            (395, 499, "M14"),
        ]
        for low, high, module in ranges:
            if low <= number <= high:
                return module, "inferred from recovered report family and number range"
    return "M17", "unclassified report; no functional ownership inferred"


def parse_roles(report_text: str) -> dict[str, str]:
    roles = {}
    pattern = re.compile(r"^\|\s*(\d+)\s+([A-Z0-9_]+)\s*\|\s*([^|]+?)\s*\|\s*(application-linked|library-or-unassigned|application-data-module|application-query-data-module)\s*\|")
    for line in report_text.splitlines():
        match = pattern.match(line.strip())
        if match:
            roles[match.group(3).strip()] = match.group(4)
    return roles


def main() -> None:
    parser = argparse.ArgumentParser(description="Generate EGFS-ERP traceability indexes from read-only reconstruction evidence.")
    parser.add_argument("evidence_root", type=Path)
    parser.add_argument("output_directory", type=Path)
    args = parser.parse_args()
    root = args.evidence_root.resolve()
    inventories = root / "inventories"
    output = args.output_directory.resolve()
    output.mkdir(parents=True, exist_ok=True)

    primary_report = root / "Asseal2005_COMPLETE_REVERSE_ENGINEERING.md"
    report_text = primary_report.read_text(encoding="utf-8")
    roles = parse_roles(report_text)
    forms = read_csv(inventories / "functional_form_inventory.csv")
    operations = read_csv(inventories / "operation_handler_map.csv")
    functions = read_csv(inventories / "complete_function_inventory.csv")

    operations_by_form = defaultdict(list)
    tables_by_form = defaultdict(set)
    for operation in operations:
        operations_by_form[operation["form_class"]].append(operation)
        tables_by_form[operation["form_class"]].update(
            item.strip() for item in operation["related_tables_from_form"].split(";") if item.strip()
        )

    form_rows = []
    form_modules = {}
    implemented_forms = {
        "TAccountsForm": {
            "status": "search-detail-hierarchy-and-current-field-crud-slices-implemented",
            "controllers": "com.egfs.erp.accounting.web.AccountSearchController;com.egfs.erp.accounting.web.AccountDetailsController;com.egfs.erp.accounting.web.AccountHierarchyController;com.egfs.erp.accounting.web.AccountManagementController",
            "services": "com.egfs.erp.accounting.service.AccountSearchService;com.egfs.erp.accounting.service.AccountDetailsService;com.egfs.erp.accounting.service.AccountHierarchyService;com.egfs.erp.accounting.service.AccountManagementService",
            "templates": "accounting/accounts/search;accounting/accounts/details;accounting/accounts/tree;accounting/accounts/form",
            "notes": "Search, details, hierarchy and CRUD for the 31 migrated fields are implemented. Original additional tabs, transaction drill-through, notes, images, distributions, approval and other actions remain open.",
        },
        "TAccZoomForm": {
            "status": "read-only-search-slice-implemented",
            "controllers": "com.egfs.erp.accounting.web.AccountSearchController",
            "services": "com.egfs.erp.accounting.service.AccountSearchService",
            "templates": "accounting/accounts/search",
            "notes": "Only read-only search/list behavior is implemented; original edit/delete/add/review actions remain open.",
        },
        "TTreeSelectAccountForm": {
            "status": "hierarchy-and-add-child-navigation-slice-implemented",
            "controllers": "com.egfs.erp.accounting.web.AccountHierarchyController;com.egfs.erp.accounting.web.AccountManagementController",
            "services": "com.egfs.erp.accounting.service.AccountHierarchyService;com.egfs.erp.accounting.service.AccountManagementService",
            "templates": "accounting/accounts/tree;fragments/account_tree;accounting/accounts/form",
            "notes": "Hierarchy navigation, expand/collapse and add-child navigation are implemented; original selection callbacks, transaction commands and shortcuts remain open.",
        },
        "TNewGroupForm": {
            "status": "empty-group-create-slice-implemented",
            "controllers": "com.egfs.erp.organization.web.BusinessGroupController",
            "services": "com.egfs.erp.organization.service.BusinessGroupService",
            "entity": "com.egfs.erp.organization.domain.BusinessGroup",
            "templates": "configuration/groups/form;configuration/groups/list",
            "notes": "Only user-supplied empty-group creation is implemented. Example, backup, external-system and copy-from-group options remain unimplemented and no demo data is seeded.",
        },
        "TSelectGroupForm": {
            "status": "group-search-list-select-edit-delete-slice-implemented",
            "controllers": "com.egfs.erp.organization.web.BusinessGroupController;com.egfs.erp.shared.web.DashboardController",
            "services": "com.egfs.erp.organization.service.BusinessGroupService",
            "entity": "com.egfs.erp.organization.domain.BusinessGroup",
            "templates": "configuration/groups/list;configuration/groups/form;dashboard",
            "notes": "Group search, list, selection and identity CRUD are implemented. The list renders the evidenced secondary-name and financial-period fields. Original filesystem paths, folder column, cache/discovery, tree/sort behavior and group-copy workflows remain open.",
        },
        "TGroupSettingsForm": {
            "status": "groupinfo-general-information-slice-implemented",
            "controllers": "com.egfs.erp.organization.web.BusinessGroupController",
            "services": "com.egfs.erp.organization.service.BusinessGroupService",
            "entity": "com.egfs.erp.organization.domain.BusinessGroup",
            "templates": "configuration/groups/form;configuration/groups/list",
            "notes": "The evidenced general-information controls are implemented without defaults. The other 227-field settings, validation lifecycle, accounts/defaults and configuration-dependent behavior remain open; runtime parity is unverified.",
        },
        "TMainForm": {
            "status": "groupinfo-main-window-synchronization-slice-implemented",
            "controllers": "com.egfs.erp.shared.web.DashboardController",
            "services": "com.egfs.erp.legacy.group.GroupInfoCompatibilityService",
            "entity": "com.egfs.erp.organization.domain.BusinessGroup",
            "templates": "dashboard",
            "notes": "Only the six-field GroupInfo synchronization is represented in the compatibility layer and selected-group card. MainForm startup, dynamic menus, seven temporary-table copies, the truncated FormShow branch and all other commands remain open.",
        },
    }
    for form in forms:
        class_name = form["class"]
        role = roles.get(class_name, "application-linked" if form["purpose_evidence"] == "VMT command mapping" else "unknown")
        module, module_basis = form_module(class_name, role)
        form_modules[class_name] = module
        target = implemented_forms.get(class_name)
        implemented = target is not None
        handlers = sorted({op["event_handler"] for op in operations_by_form[class_name] if op["event_handler"]})
        form_rows.append({
            "resource": form["resource"], "original_class": class_name,
            "original_caption": form["caption"], "resource_role": role,
            "module_id": module, "module_name": MODULES[module],
            "module_basis": module_basis, "command_ids": form["command_ids"],
            "object_count": form["object_count"], "event_binding_count": form["event_bindings"],
            "database_property_count": form["database_properties"],
            "original_event_handlers": ";".join(handlers),
            "original_tables": ";".join(sorted(tables_by_form[class_name])),
            "implementation_status": target["status"] if implemented else "not-implemented",
            "java_controller": target["controllers"] if implemented else "",
            "java_service": target["services"] if implemented else "",
            "java_entities": target.get("entity", "com.egfs.erp.accounting.domain.Account") if implemented else "",
            "thymeleaf_templates": target["templates"] if implemented else "",
            "resource_file_offset": form["resource_file_offset"],
            "notes": target["notes"] if implemented else "No runtime parity has been established.",
        })
    write_csv(output / "forms.csv", list(form_rows[0]), form_rows)

    method_rows = []
    for function in functions:
        owner = function["containing_class_or_module"] or function["related_screen_or_feature"]
        module = form_modules.get(owner)
        basis = "owning form mapping"
        if not module:
            if function["external"] == "True" or not owner:
                module = "M23"
                basis = "native import or unattributed function"
            else:
                module = match_rules(owner, FORM_RULES, "M23")
                basis = "owner-name inference" if module != "M23" else "unattributed native/runtime function"
        implemented = function["address"].lower() in {"0x9c1f70", "0x9c8390", "0x8eddc0", "0x9e8ee4"}
        java_class = ""
        java_method = ""
        if function["address"].lower() == "0x9c1f70":
            java_class = "com.egfs.erp.accounting.service.AccountBalanceCalculator"
            java_method = "calculate"
        elif function["address"].lower() == "0x9c8390":
            java_class = "com.egfs.erp.accounting.service.AccountSearchService"
            java_method = "search"
        elif function["address"].lower() == "0x8eddc0":
            java_class = "com.egfs.erp.organization.web.BusinessGroupController"
            java_method = "list"
        elif function["address"].lower() == "0x9e8ee4":
            java_class = "com.egfs.erp.legacy.group.GroupInfoCompatibilityService"
            java_method = "synchronizeFromGroupInfo"
        traceability_note = "Search implementation follows DFM fields; no balance calculation parity is claimed."
        if function["address"].lower() == "0x8eddc0":
            traceability_note = "Only the evidenced secondary-name and financial-period selector columns are represented; filesystem paths, cache/discovery and sort/tree behavior are unverified."
        elif function["address"].lower() == "0x9e8ee4":
            traceability_note = "Only the six-field GroupInfo synchronization is represented; startup, dynamic menus, lifecycle and original runtime parity remain unverified."
        method_rows.append({
            "address": function["address"], "original_owner": owner,
            "original_method": function["method_or_function"],
            "module_id": module, "module_name": MODULES[module], "mapping_basis": basis,
            "recovery_status": function["recovery_status"], "confidence": function["confidence"],
            "pseudocode_path": function["pseudocode_path"],
            "called_functions_partial": function["called_functions_partial"],
            "implementation_status": "evidence-reviewed; slice partially represented" if implemented else "not-implemented",
            "java_class": java_class,
            "java_method": java_method,
            "traceability_note": traceability_note if implemented else "",
        })
    write_csv(output / "methods.csv", list(method_rows[0]), method_rows)

    columns = read_csv(inventories / "paradox_columns.csv")
    columns_by_path = defaultdict(list)
    for column in columns:
        columns_by_path[column["path"]].append(column)
    paradox_files = json.loads((inventories / "paradox_files.json").read_text(encoding="utf-8"))["files"]
    table_rows = []
    for file in paradox_files:
        if not file["file_type"].startswith("Paradox table"):
            continue
        path = file["relative_path"]
        table_columns = columns_by_path[path]
        logical = Path(path).stem
        module = table_module(path, file["table_name"])
        is_account = path.lower() == "emptydatafiles/accounts.db"
        table_rows.append({
            "source_path": path, "source_internal_table_name": file["table_name"],
            "source_sha256": file["sha256"], "declared_record_count": file["record_count"],
            "field_count": len(table_columns), "primary_key_fields": ";".join(c["field"] for c in table_columns if c["primary_key"] == "True"),
            "module_id": module, "module_name": MODULES[module],
            "postgresql_table_candidate": "account" if is_account else snake_case(logical),
            "java_entity": "com.egfs.erp.accounting.domain.Account" if is_account else "",
            "migration_status": "initial-read-model-postgresql-16-validated" if is_account else "planned-not-migrated",
            "relationship_status": "FatherNo self-relation identified; constraints deferred pending orphan analysis" if is_account else "unresolved",
            "transformation_note": "91 physical columns retained in migration plan; 31 source fields implemented; V1-V5 and current read/CRUD workflows validated on PostgreSQL 16.16" if is_account else "Physical schema inventoried; target design not yet approved",
        })
    write_csv(output / "tables.csv", list(table_rows[0]), table_rows)

    report_operations = json.loads((inventories / "report_logic_operations.json").read_text(encoding="utf-8"))
    operation_counts = Counter(op["report"] for op in report_operations)
    report_rows = []
    variant_dirs = [("active", inventories), ("english", inventories / "english_reports"), ("country", inventories / "country_reports")]
    for variant, directory in variant_dirs:
        sql_rows = json.loads((directory / "sql_statements.json").read_text(encoding="utf-8"))
        sql_by_report = defaultdict(list)
        for sql in sql_rows:
            sql_by_report[sql["source"]].append(sql["sql"])
        dialogs = {item["path"]: item["text"] for item in json.loads((directory / "report_dialogs.json").read_text(encoding="utf-8"))}
        for report in read_csv(directory / "report_inventory.csv"):
            path = report["path"]
            script = report["script_path"]
            dialog = report["dialog_path"]
            tables = set(re.findall(r"(?i)\bfrom\s+[\"']?([A-Za-z0-9_.]+)", " ".join(sql_by_report[path])))
            if dialog in dialogs:
                tables.update(re.findall(r"(?im)^Table\s+([A-Za-z0-9_.]+)", dialogs[dialog]))
            module, basis = report_module(path, report["caption"], tables)
            stem = Path(path).stem
            command_candidate = str(1000 + int(stem)) if stem.isdigit() and int(stem) <= 999 else ""
            report_rows.append({
                "variant": variant, "original_report": path, "original_caption": report["caption"],
                "original_sha256": report["sha256"], "module_id": module, "module_name": MODULES[module],
                "mapping_basis": basis, "command_id_candidate": command_candidate,
                "command_mapping_confidence": "inferred numeric report family; requires dispatcher/runtime confirmation" if command_candidate else "unresolved",
                "script_path": script, "dialog_path": dialog,
                "dataset_count": report["dataset_count"], "query_count": report["query_count"],
                "field_definition_count": report["field_definition_count"],
                "script_operation_count": operation_counts[script] if script else 0,
                "referenced_tables": ";".join(sorted(tables)),
                "sql_statements": " || ".join(sql_by_report[path]),
                "implementation_status": "not-implemented", "jasper_template": "",
                "verification_status": "not-rendered; original output unavailable for comparison",
            })
    write_csv(output / "reports.csv", list(report_rows[0]), report_rows)

    module_rows = []
    for module, name in MODULES.items():
        module_rows.append({
            "module_id": module,
            "module_name": name,
            "form_count": sum(row["module_id"] == module for row in form_rows),
            "method_count": sum(row["module_id"] == module for row in method_rows),
            "physical_table_count": sum(row["module_id"] == module for row in table_rows),
            "report_variant_count": sum(row["module_id"] == module for row in report_rows),
            "implemented_form_count": sum(row["module_id"] == module and row["implementation_status"] != "not-implemented" for row in form_rows),
            "implemented_report_count": sum(row["module_id"] == module and row["implementation_status"] != "not-implemented" for row in report_rows),
        })
    write_csv(output / "module_summary.csv", list(module_rows[0]), module_rows)

    assert len(form_rows) == 407, len(form_rows)
    assert len(method_rows) == 24283, len(method_rows)
    assert len(table_rows) == 123, len(table_rows)
    assert len(report_rows) == 589, len(report_rows)

    source_paths = [primary_report, root / "Asseal2005_FUNCTIONAL_RECONSTRUCTION.md", root / "evidence/asseal_final_checkpoint.json"]
    source_paths += [inventories / name for name in ["functional_form_inventory.csv", "operation_handler_map.csv", "complete_function_inventory.csv", "paradox_files.json", "paradox_columns.csv", "report_logic_operations.json"]]
    source_paths += [path for path in [
        inventories / "groupinfo_configuration_evidence.json",
        inventories / "ghidra_rtti_seeds.tsv",
        root / "evidence/runtime_continuation.json",
        root / "evidence/rtti_seeded_query_933ad4.json",
        root / "evidence/incremental_priority_recovery.json",
        root / "evidence/incremental_configuration_dependencies.json",
        root / "evidence/incremental_beforepost_dependencies.json",
        root / "evidence/incremental_group_lifecycle.json",
        root / "evidence/incremental_group_open_tail_seeded.json",
        root / "evidence/incremental_group_operation_details.json",
        root / "evidence/new_group_emptydatafiles.json",
        root / "evidence/beforepost_shared_callee_review.json",
        root / "evidence/beforepost_handler_recovery_review.json",
        root / "evidence/group_settings_validation_review.json",
        root / "evidence/group_lifecycle_review.json",
        root / "evidence/runtime_dump_review.json",
        root / "evidence/runtime_vm_feasibility_v8.json",
        root / "evidence/mainform_startup_inventory_v8.json",
        root / "evidence/startup_lifecycle_review_v8.json",
        root / "evidence/mainform_formshow_v8/mainform_formshow_decompiler_styles.json",
        root / "evidence/incremental_mainform_startup_v8.json",
        root / "evidence/incremental_startup_login_v8.json",
        root / "evidence/incremental_startup_login_dependencies_v8.json",
        root / "evidence/beforepost_listing_repair/beforepost_listing_repair.json",
        root / "evidence/beforepost_listing_repair_attempt4/beforepost_listing_repair.json",
        inventories / "ghidra_recovery_seeds.tsv",
        inventories / "ghidra_group_tail_seeds.tsv",
        inventories / "ghidra_group_detail_seeds.tsv",
        inventories / "new_group_emptydatafiles_inventory.csv",
    ] if path.exists()]
    manifest = {
        "evidence_root": str(root),
        "source_sha256": {path.relative_to(root).as_posix(): hashlib.sha256(path.read_bytes()).hexdigest() for path in source_paths},
        "counts": {"forms": len(form_rows), "methods": len(method_rows), "physical_tables": len(table_rows), "reports": len(report_rows)},
        "module_counts": dict(sorted(Counter(row["module_id"] for row in form_rows).items())),
        "method_recovery_counts": dict(sorted(Counter(row["recovery_status"] for row in method_rows).items())),
        "interpretation_boundary": "Module ownership is inferred unless the row explicitly cites VMT/resource evidence. Generated indexes do not establish runtime behavior or implementation completeness.",
    }
    v7_observations = {}
    new_group_evidence_path = root / "evidence/new_group_emptydatafiles.json"
    if new_group_evidence_path.exists():
        new_group_evidence = json.loads(new_group_evidence_path.read_text(encoding="utf-8"))
        v7_observations.update({
            "empty_group_logical_file_count": len(new_group_evidence["entries"]),
            "empty_group_sidecar_count": sum(entry["source_file_count"] for entry in new_group_evidence["entries"]),
            "empty_group_nonempty_source_tables": sum((entry["declared_record_count"] or 0) > 0 for entry in new_group_evidence["entries"]),
        })
    shared_callee_path = root / "evidence/beforepost_shared_callee_review.json"
    if shared_callee_path.exists():
        v7_observations["beforepost_shared_callee_count"] = len(json.loads(shared_callee_path.read_text(encoding="utf-8"))["records"])
    handler_review_path = root / "evidence/beforepost_handler_recovery_review.json"
    if handler_review_path.exists():
        handlers = json.loads(handler_review_path.read_text(encoding="utf-8"))["records"]
        v7_observations["beforepost_handler_count"] = len(handlers)
        v7_observations["beforepost_handlers_with_recovered_pseudocode"] = sum(
            handler["status"] == "pseudocode-recovered" for handler in handlers)
    startup_evidence_path = root / "evidence/mainform_startup_inventory_v8.json"
    if startup_evidence_path.exists():
        startup_evidence = json.loads(startup_evidence_path.read_text(encoding="utf-8"))
        v7_observations.update({
            "mainform_startup_copy_count": len(startup_evidence["entries"]),
            "mainform_startup_sidecar_count": sum(len(entry["source_files"]) for entry in startup_evidence["entries"]),
            "mainform_startup_nonempty_source_tables": sum(entry["declared_record_count"] > 0 for entry in startup_evidence["entries"]),
            "mainform_formshow_recovery_status": startup_evidence["method"]["recovery_status"],
        })
    if v7_observations:
        manifest["v7_observations"] = v7_observations
    (output / "evidence_manifest.json").write_text(json.dumps(manifest, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")
    print(json.dumps(manifest["counts"], indent=2))


if __name__ == "__main__":
    main()
