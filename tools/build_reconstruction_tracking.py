import csv
import json
import sys
from collections import Counter
from pathlib import Path

STATUSES = {
    "INVENTORIED", "INVESTIGATION_REQUIRED", "PARTIALLY_UNDERSTOOD",
    "IMPLEMENTATION_IN_PROGRESS", "IMPLEMENTED", "VERIFIED", "BLOCKED",
}


def read_csv(path):
    with path.open(encoding="utf-8-sig", newline="") as stream:
        return list(csv.DictReader(stream))


def write_csv(path, rows):
    with path.open("w", encoding="utf-8", newline="") as stream:
        writer = csv.DictWriter(stream, fieldnames=list(rows[0]))
        writer.writeheader()
        writer.writerows(rows)


def table_key(value):
    name = value.replace("\\", "/").rsplit("/", 1)[-1]
    return name[:-3].lower() if name.lower().endswith(".db") else name.lower()


def main():
    evidence_root = Path(sys.argv[1]).resolve()
    output = Path(sys.argv[2]).resolve()
    inventories = evidence_root / "inventories"
    forms = read_csv(output / "forms.csv")
    reports = read_csv(output / "reports.csv")
    tables = read_csv(output / "tables.csv")
    operations = read_csv(inventories / "operation_handler_map.csv")
    complete_methods = {row["address"]: row for row in read_csv(inventories / "complete_function_inventory.csv")}
    groupinfo_path = inventories / "groupinfo_configuration_evidence.json"
    groupinfo = json.loads(groupinfo_path.read_text(encoding="utf-8")) if groupinfo_path.exists() else None

    pseudo_forms = {row["form"] for row in operations if row["pseudocode_path"]}
    method_by_form = {}
    for row in operations:
        if row["handler_address"]:
            method_by_form.setdefault(row["form"], set()).add(
                f"{row['form_class']}.{row['event_handler']}@{row['handler_address']}")
    tests = {
        "TAccountsForm": "ManagementWorkflowIntegrationTest; PostgreSqlAccountsIntegrationTest; PostgreSqlHttpIntegrationTest",
        "TAccZoomForm": "ApplicationWorkflowIntegrationTest; PostgreSqlAccountsIntegrationTest; PostgreSqlHttpIntegrationTest",
        "TTreeSelectAccountForm": "ManagementWorkflowIntegrationTest; PostgreSqlAccountsIntegrationTest; PostgreSqlHttpIntegrationTest",
        "TNewGroupForm": "ManagementWorkflowIntegrationTest; PostgreSqlHttpIntegrationTest",
        "TSelectGroupForm": "ManagementWorkflowIntegrationTest; PostgreSqlHttpIntegrationTest",
    }
    tracking = []
    for form in forms:
        resource = form["resource"]
        implemented = form["implementation_status"] != "not-implemented"
        if implemented:
            status = "IMPLEMENTED"
        elif resource in pseudo_forms:
            status = "PARTIALLY_UNDERSTOOD"
        elif form["original_event_handlers"]:
            status = "INVESTIGATION_REQUIRED"
        else:
            status = "INVENTORIED"
        tracking.append({
            "component_id": resource,
            "component_kind": "FORM",
            "original_form": f"{form['original_class']} ({resource})",
            "original_method": ";".join(sorted(method_by_form.get(resource, set()))),
            "original_table": form["original_tables"],
            "original_report": "",
            "available_evidence": "Original DFM; control/event inventory; RTTI map; form-level database declarations",
            "confidence": "confirmed-static-resource-and-rtti" if form["original_event_handlers"] else "confirmed-static-resource-only",
            "status": status,
            "current_implementation_status": form["implementation_status"],
            "missing_functionality": form["notes"],
            "required_investigation": "Controlled runtime replay; handler/body recovery; validation, transaction and report dependencies",
            "implementation_location": ";".join(filter(None, [form["java_controller"], form["java_service"], form["thymeleaf_templates"]])),
            "automated_tests": tests.get(resource, ""),
            "verification_evidence": "Target tests passed; original runtime parity not observed" if implemented else "No implementation verification",
            "legacy_runtime_parity": "UNVERIFIED",
        })

    runtime_message = "No main UI observed; previous instrumented startup raised EPrivilege before the main window"
    tracking.append({
        "component_id": "RUNTIME-STARTUP", "component_kind": "RUNTIME",
        "original_form": "TMainForm; startup/login/group-selection forms",
        "original_method": "TMainForm.FormCreate@0x9de148; TMainForm.FormShow@0x9e3540; TDM.DMCreate@0xaf60b0",
        "original_table": "GroupInfo.DB; Users.DB; CommandsList.DB; MainMenu.DB", "original_report": "",
        "available_evidence": "evidence/runtime_observations.json; PE image mapping; fixed image base 0x400000; no TLS callbacks; reported EPrivilege address outside image",
        "confidence": "observed-failure; root-cause-unresolved", "status": "BLOCKED",
        "current_implementation_status": "not-observed", "missing_functionality": runtime_message,
        "required_investigation": "Disposable Windows VM with synthetic data and no external network; replay without Frida and capture startup/login/menu/database initialization",
        "implementation_location": "", "automated_tests": "",
        "verification_evidence": "No safe uninstrumented replay performed", "legacy_runtime_parity": "BLOCKED",
    })
    for method, address in (("TMultiMoneyIOForm.QueryBeforePost", "0x933ad4"),
                            ("TCashTransactionsForm.QueryBeforePost", "0x939e88"),
                            ("TDeliveryNotesForm.QueryBeforePost", "0x94a740")):
        method_evidence = complete_methods[address]
        method_status = ("PARTIALLY_UNDERSTOOD" if method_evidence["pseudocode_path"]
                         or method_evidence["recovery_status"] == "assembly-recovered-pseudocode-unavailable"
                         else "INVESTIGATION_REQUIRED")
        tracking.append({
            "component_id": f"METHOD-{address[2:]}", "component_kind": "METHOD",
            "original_form": method.split(".")[0], "original_method": f"{method}@{address}",
            "original_table": "See operation_handler_map and recovered handler dependencies", "original_report": "",
            "available_evidence": f"RTTI-confirmed address {address}; ordinary function prologue and nonzero code bytes; current recovery={method_evidence['recovery_status']}; Evidence={method_evidence['evidence_id']}", 
            "confidence": "confirmed-rtti-address-only", "status": "INVESTIGATION_REQUIRED",
            "current_implementation_status": "not-implemented", "missing_functionality": "BeforePost validation and side effects unresolved",
            "required_investigation": "RTTI-seeded Ghidra recovery; instructions, callers, callees, field offsets and related validators",
            "implementation_location": "", "automated_tests": "",
            "verification_evidence": "No body or runtime behavior verified", "legacy_runtime_parity": "UNVERIFIED",
        })
    if groupinfo is not None:
        tracking.append({
            "component_id": "GROUPINFO-CONFIGURATION", "component_kind": "CONFIGURATION",
            "original_form": "TGroupSettingsForm; TNewGroupForm; TSelectGroupForm; TBalanceSheetForm; TRecreateAccTransForm",
            "original_method": "TDM.GroupInfoAfterOpen@0xaf8c9c; TDM.GroupInfoAfterPost@0xaf8cb8; TGroupSettingsForm handlers",
            "original_table": "GroupInfo.DB", "original_report": "Configuration-dependent report behavior requires individual links",
            "available_evidence": f"227 physical fields; 2,228-byte record; {groupinfo['bound_field_count']} fields with data-aware bindings; one decoded record; groupinfo_configuration_evidence.json",
            "confidence": "confirmed-schema-record-and-bindings", "status": "PARTIALLY_UNDERSTOOD",
            "current_implementation_status": "group identity slice only; 227-field configuration not migrated",
            "missing_functionality": "Initialization defaults, complete validation, posting effects, configuration-dependent forms and import/restore semantics",
            "required_investigation": "Recover GroupInfo lifecycle and GroupSettings handlers; classify all fields; replay settings and dependent workflows",
            "implementation_location": "organization/BusinessGroupService; configuration/groups",
            "automated_tests": tests["TNewGroupForm"], "verification_evidence": "Only group identity target slice tested",
            "legacy_runtime_parity": "UNVERIFIED",
        })
    assert all(row["status"] in STATUSES for row in tracking)
    write_csv(output / "reconstruction_tracking.csv", tracking)

    nodes = []
    edges = []
    edge_keys = set()
    for form in forms:
        nodes.append({"id": f"form:{form['resource']}", "kind": "FORM", "label": form["original_class"], "module": form["module_id"]})
        for method in sorted(method_by_form.get(form["resource"], set())):
            method_id = "method:" + method.rsplit("@", 1)[1]
            nodes.append({"id": method_id, "kind": "METHOD", "label": method, "module": form["module_id"]})
            edge_keys.add(("form:" + form["resource"], method_id, "FORM_HAS_METHOD", "confirmed-event-rtti"))
        for table in filter(None, form["original_tables"].split(";")):
            table_id = "table:" + table_key(table)
            nodes.append({"id": table_id, "kind": "TABLE", "label": table, "module": form["module_id"]})
            edge_keys.add(("form:" + form["resource"], table_id, "FORM_USES_TABLE", "confirmed-form-metadata"))

    graph_methods = list(complete_methods.values())
    incremental_path = inventories / "incremental_recovery.csv"
    if incremental_path.exists():
        for recovered in read_csv(incremental_path):
            if recovered["address"] not in complete_methods:
                graph_methods.append({
                    "address": recovered["address"], "method_or_function": recovered["method"],
                    "called_functions_partial": recovered["called_functions_partial"],
                    "recovery_status": recovered["recovery_status"], "module_id": "",
                })

    for method in graph_methods:
        if not method["called_functions_partial"]:
            continue
        method_id = "method:" + method["address"]
        nodes.append({"id": method_id, "kind": "METHOD", "label": method["method_or_function"],
                      "module": method.get("module_id", "")})
        for callee in filter(None, method["called_functions_partial"].split(";")):
            callee_id = "method:0x" + callee.removeprefix("0x")
            nodes.append({"id": callee_id, "kind": "METHOD", "label": callee_id, "module": method.get("module_id", "")})
            edge_keys.add((method_id, callee_id, "METHOD_CALLS", method["recovery_status"]))

    for row in operations:
        if row["handler_address"] and row["tables_referenced_in_handler"]:
            method_id = "method:" + row["handler_address"]
            for table in filter(None, row["tables_referenced_in_handler"].split(";")):
                table_id = "table:" + table_key(table)
                nodes.append({"id": table_id, "kind": "TABLE", "label": table, "module": ""})
                edge_keys.add((method_id, table_id, "METHOD_USES_TABLE", "confirmed-handler-metadata"))

    for row in read_csv(inventories / "functional_form_inventory.csv"):
        for command in json.loads(row["command_ids"]):
            command_id = f"command:{command}"
            nodes.append({"id": command_id, "kind": "COMMAND", "label": str(command), "module": ""})
            edge_keys.add((command_id, "form:" + row["resource"], "COMMAND_CREATES_FORM", row["purpose_evidence"]))

    for table in tables:
        table_id = "table:" + table_key(table["source_path"])
        nodes.append({"id": table_id, "kind": "TABLE", "label": table["source_path"], "module": table["module_id"],
                      "physical_sha256": table["source_sha256"]})
    for report in reports:
        report_id = "report:" + report["variant"] + ":" + report["original_report"]
        nodes.append({"id": report_id, "kind": "REPORT", "label": report["original_report"], "module": report["module_id"],
                      "sha256": report["original_sha256"]})
        for table in filter(None, report["referenced_tables"].split(";")):
            table_id = "table:" + table_key(table)
            nodes.append({"id": table_id, "kind": "TABLE", "label": table, "module": report["module_id"]})
            edge_keys.add((report_id, table_id, "REPORT_USES_TABLE", "confirmed-report-dataset-script"))
        if report["command_id_candidate"]:
            command_id = "command:" + report["command_id_candidate"]
            nodes.append({"id": command_id, "kind": "COMMAND", "label": report["command_id_candidate"], "module": report["module_id"]})
            edge_keys.add((command_id, report_id, "COMMAND_REPORT_CANDIDATE", "inferred-numeric-family-not-runtime-confirmed"))

    for method_id, label, rule, report_name in (
        ("method:0x9c1f70", "TAccountsForm.QueryCalcFields", "RULE-ACCOUNT-BALANCE", "10.QR2"),
    ):
        nodes.append({"id": method_id, "kind": "METHOD", "label": label, "module": "M01"})
        nodes.append({"id": "rule:" + rule, "kind": "BUSINESS_RULE", "label": rule, "module": "M01"})
        edge_keys.add((method_id, "rule:" + rule, "METHOD_IMPLEMENTS_RULE", "reviewed-pseudocode"))
        for report in reports:
            if report["original_report"] == report_name:
                edge_keys.add(("rule:" + rule, "report:" + report["variant"] + ":" + report_name,
                               "RULE_USED_BY_REPORT", "reviewed-report-script"))
    nodes.append({"id": "rule:RULE-ACCOUNT-ROOTS", "kind": "BUSINESS_RULE", "label": "RULE-ACCOUNT-ROOTS", "module": "M01"})
    edge_keys.add(("command:10", "rule:RULE-ACCOUNT-ROOTS", "COMMAND_USES_RULE", "recovered-FatherNo-less-than-1"))
    edge_keys.add(("rule:RULE-ACCOUNT-ROOTS", "table:accounts", "RULE_USES_TABLE", "Accounts.FatherNo"))

    unique_nodes = {node["id"]: node for node in nodes}
    for source, target, kind, evidence in sorted(edge_keys):
        edges.append({"source": source, "target": target, "kind": kind, "evidence": evidence})
    graph = {
        "evidence_kind": "static-reconstruction-dependency-graph",
        "nodes": sorted(unique_nodes.values(), key=lambda node: node["id"]),
        "edges": edges,
        "counts": {"nodes": len(unique_nodes), "edges": len(edges), "edge_kinds": dict(Counter(edge["kind"] for edge in edges))},
        "limitations": [
            "Static links do not establish runtime reachability or complete call coverage.",
            "COMMAND_REPORT_CANDIDATE edges are inferred numeric families, not confirmed dispatcher links.",
            "Indirect calls and unresolved method bodies are absent from method-level dependencies.",
            "Forms without recovered command links remain present; absence is not removal from reconstruction scope.",
        ],
    }
    (output / "reconstruction_dependencies.json").write_text(
        json.dumps(graph, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")
    write_csv(output / "reconstruction_edges.csv", edges)
    print(json.dumps({"tracking_rows": len(tracking), "statuses": dict(Counter(row["status"] for row in tracking)),
                      "dependency_nodes": len(unique_nodes), "dependency_edges": len(edges)}, indent=2))


if __name__ == "__main__":
    main()
