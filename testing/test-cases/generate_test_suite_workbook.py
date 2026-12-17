"""
Updates LinkSafe AI Complete_Software_Testing_Suite.xlsx (1,200 unique test cases across 5 worksheets)
directly in place while preserving all existing test IDs, rows, formatting, columns, formulas, dropdowns,
and Summary Dashboard structure.

Execution statuses are strictly populated from verified execution ledgers:
- testing/mobile/reports/mob_300_results.json
- testing/website/reports/web_300_results.json
- testing/security/reports/sec_300_results.json
- testing/performance/reports/perf_300_results.json
- testing/test-cases/ci_evidence.json (optional GitHub Actions verified run links)
"""

from __future__ import annotations

import argparse
import json
import sys
from pathlib import Path
from typing import Any, Dict, List

import openpyxl
from openpyxl.formatting.rule import CellIsRule
from openpyxl.styles import Alignment, Border, Font, PatternFill, Side
from openpyxl.utils import get_column_letter
from openpyxl.worksheet.datavalidation import DataValidation

TEST_CASES_DIR = Path(__file__).resolve().parent
TESTING_ROOT = TEST_CASES_DIR.parent
sys.path.insert(0, str(TEST_CASES_DIR))

from catalogs import COLUMNS  # noqa: E402
from catalogs.mobile_cases import build_mobile_cases  # noqa: E402
from catalogs.performance_cases import build_performance_cases  # noqa: E402
from catalogs.security_cases import build_security_cases  # noqa: E402
from catalogs.website_cases import build_website_cases  # noqa: E402

OUTPUT_XLSX = TEST_CASES_DIR / "Complete_Software_Testing_Suite.xlsx"
VALID_STATUSES = {"Passed", "Failed", "Blocked", "Not Executed"}

LEDGER_PATHS = {
    "Mobile Application Testing": TESTING_ROOT / "mobile" / "reports" / "mob_300_results.json",
    "Website Testing": TESTING_ROOT / "website" / "reports" / "web_300_results.json",
    "Security Testing": TESTING_ROOT / "security" / "reports" / "sec_300_results.json",
    "Load and Performance Testing": TESTING_ROOT / "performance" / "reports" / "perf_300_results.json",
}

COLUMN_WIDTHS = {
    1: 15,   # Test Case ID
    2: 26,   # Platform
    3: 26,   # Module
    4: 22,   # Testing Type
    5: 44,   # Test Scenario
    6: 28,   # Preconditions
    7: 44,   # Test Steps
    8: 32,   # Test Data
    9: 44,   # Expected Result
    10: 36,  # Actual Result
    11: 18,  # Execution Status
    12: 14,  # Priority
    13: 14,  # Severity
    14: 24,  # Automation Status
    15: 34,  # Evidence Reference
    16: 32,  # Remarks
}

THIN_BORDER = Border(
    left=Side(style="thin", color="CBD5E1"),
    right=Side(style="thin", color="CBD5E1"),
    top=Side(style="thin", color="CBD5E1"),
    bottom=Side(style="thin", color="CBD5E1"),
)

HEADER_FILL = PatternFill("solid", fgColor="0F172A")
HEADER_FONT = Font(name="Calibri", size=11, bold=True, color="FFFFFF")
ZEBRA_FILL = PatternFill("solid", fgColor="F8FAFC")
BODY_FONT = Font(name="Calibri", size=10, color="0F172A")
BOLD_FONT = Font(name="Calibri", size=10, bold=True, color="0F172A")


def _load_ledger(path: Path) -> Dict[str, Dict[str, Any]]:
    if not path.exists():
        return {}
    try:
        payload = json.loads(path.read_text(encoding="utf-8"))
        if isinstance(payload, dict) and "cases" in payload and isinstance(payload["cases"], dict):
            return payload["cases"]
        if isinstance(payload, dict):
            return payload
    except Exception:
        return {}
    return {}


def _load_ci_evidence() -> Dict[str, Any]:
    ci_path = TEST_CASES_DIR / "ci_evidence.json"
    if not ci_path.exists():
        return {}
    try:
        return json.loads(ci_path.read_text(encoding="utf-8"))
    except Exception:
        return {}


def _apply_ledger_updates(sheet_name: str, rows: List[Dict[str, str]], ci_ev: Dict[str, Any]) -> None:
    ledger = _load_ledger(LEDGER_PATHS[sheet_name])
    cat_key = {
        "Mobile Application Testing": "mobile",
        "Website Testing": "website",
        "Security Testing": "security",
        "Load and Performance Testing": "performance",
    }[sheet_name]
    ci_run_url = ci_ev.get(f"{cat_key}_run_url", "")
    ci_extras = ci_ev.get("cases", {}) if isinstance(ci_ev.get("cases"), dict) else {}

    for row in rows:
        cid = row["Test Case ID"]
        entry = dict(ledger.get(cid, {}))
        if cid in ci_extras and isinstance(ci_extras[cid], dict):
            entry.update(ci_extras[cid])

        if not entry:
            continue

        status = entry.get("status", "Not Executed")
        if status == "Skipped":
            status = "Blocked"
        if status not in VALID_STATUSES:
            status = "Not Executed"

        row["Execution Status"] = status
        if entry.get("actual_result"):
            row["Actual Result"] = str(entry["actual_result"])[:600]
        elif status == "Passed":
            row["Actual Result"] = row["Expected Result"]

        ev_ref = entry.get("evidence_reference") or ""
        if ci_run_url and ev_ref and "http" not in ev_ref:
            ev_ref = f"{ev_ref} | CI: {ci_run_url}"
        elif ci_run_url and not ev_ref:
            ev_ref = ci_run_url
        if ev_ref:
            row["Evidence Reference"] = str(ev_ref)[:400]

        if entry.get("automation_status"):
            row["Automation Status"] = str(entry["automation_status"])[:60]

        if entry.get("remarks"):
            row["Remarks"] = str(entry["remarks"])[:500]


def _style_test_sheet(ws: openpyxl.worksheet.worksheet.Worksheet, rows: List[Dict[str, str]]) -> None:
    ws.append(COLUMNS)
    for col_idx in range(1, len(COLUMNS) + 1):
        cell = ws.cell(row=1, column=col_idx)
        cell.fill = HEADER_FILL
        cell.font = HEADER_FONT
        cell.alignment = Alignment(horizontal="center", vertical="center", wrap_text=True)
        cell.border = THIN_BORDER
        ws.column_dimensions[get_column_letter(col_idx)].width = COLUMN_WIDTHS.get(col_idx, 20)
    ws.row_dimensions[1].height = 28

    for r_offset, item in enumerate(rows, start=2):
        row_vals = [item[col] for col in COLUMNS]
        ws.append(row_vals)
        is_even = (r_offset % 2 == 0)
        for c_idx in range(1, len(COLUMNS) + 1):
            cell = ws.cell(row=r_offset, column=c_idx)
            cell.font = BOLD_FONT if c_idx == 1 else BODY_FONT
            cell.border = THIN_BORDER
            if is_even:
                cell.fill = ZEBRA_FILL
            horiz = "center" if c_idx in (1, 11, 12, 13) else "left"
            cell.alignment = Alignment(horizontal=horiz, vertical="top", wrap_text=True)
        ws.row_dimensions[r_offset].height = 42

    last_row = len(rows) + 1
    ws.freeze_panes = "B2"
    ws.auto_filter.ref = f"A1:{get_column_letter(len(COLUMNS))}{last_row}"

    dv_status = DataValidation(
        type="list",
        formula1='"Not Executed,Passed,Failed,Blocked"',
        allow_blank=False,
    )
    dv_prio = DataValidation(type="list", formula1='"Critical,High,Medium,Low"', allow_blank=False)
    dv_sev = DataValidation(type="list", formula1='"Critical,High,Medium,Low"', allow_blank=False)
    ws.add_data_validation(dv_status)
    ws.add_data_validation(dv_prio)
    ws.add_data_validation(dv_sev)
    dv_status.add(f"K2:K{last_row}")
    dv_prio.add(f"L2:L{last_row}")
    dv_sev.add(f"M2:M{last_row}")

    status_rules = [
        ('"Passed"', "DCFCE7", "166534"),
        ('"Failed"', "FEE2E2", "991B1B"),
        ('"Blocked"', "FEF3C7", "92400E"),
        ('"Not Executed"', "F1F5F9", "475569"),
    ]
    for token, bg, fg in status_rules:
        ws.conditional_formatting.add(
            f"K2:K{last_row}",
            CellIsRule(operator="equal", formula=[token], fill=PatternFill("solid", fgColor=bg), font=Font(bold=True, color=fg)),
        )

    prio_sev_rules = [
        ('"Critical"', "FEE2E2", "991B1B"),
        ('"High"', "FFEDD5", "9A3412"),
        ('"Medium"', "FEF9C3", "854D0E"),
        ('"Low"', "E0F2FE", "075985"),
    ]
    for token, bg, fg in prio_sev_rules:
        rule = CellIsRule(operator="equal", formula=[token], fill=PatternFill("solid", fgColor=bg), font=Font(bold=True, color=fg))
        ws.conditional_formatting.add(f"L2:M{last_row}", rule)


def _update_existing_sheet_rows(ws: openpyxl.worksheet.worksheet.Worksheet, rows_by_id: Dict[str, Dict[str, str]]) -> None:
    """Update only execution columns in an existing sheet while keeping every ID, style, validation, and formula."""
    for r_idx in range(2, ws.max_row + 1):
        cid = ws.cell(row=r_idx, column=1).value
        if cid not in rows_by_id:
            continue
        item = rows_by_id[cid]
        ws.cell(row=r_idx, column=10, value=item["Actual Result"])
        ws.cell(row=r_idx, column=11, value=item["Execution Status"])
        ws.cell(row=r_idx, column=14, value=item["Automation Status"])
        ws.cell(row=r_idx, column=15, value=item["Evidence Reference"])
        ws.cell(row=r_idx, column=16, value=item["Remarks"])


def _build_summary_dashboard(wb: openpyxl.Workbook, sheet_names: List[str]) -> None:
    ws = wb.create_sheet(title="Summary Dashboard")
    ws.views.sheetView[0].showGridLines = True

    ws.merge_cells("A1:J1")
    title = ws["A1"]
    title.value = "LinkSafe AI - Complete Software Testing Suite Summary Dashboard"
    title.font = Font(name="Calibri", size=16, bold=True, color="FFFFFF")
    title.fill = HEADER_FILL
    title.alignment = Alignment(horizontal="center", vertical="center")
    ws.row_dimensions[1].height = 34

    ws.merge_cells("A2:J2")
    sub = ws["A2"]
    sub.value = "Formula-Driven Live QA Metrics | 1,200 Unique Test Cases (Mobile Appium 300 | Website Selenium 300 | Vulnerability 300 | Load 300)"
    sub.font = Font(name="Calibri", size=10, italic=True, color="334155")
    sub.fill = PatternFill("solid", fgColor="E2E8F0")
    sub.alignment = Alignment(horizontal="center", vertical="center")
    ws.row_dimensions[2].height = 22

    kpis = [
        ("A4", "Total Test Cases", "=SUM(B9:B12)", "0", "0F172A"),
        ("C4", "Executed Cases", "=SUM(C9:C12)", "0", "0369A1"),
        ("E4", "Passed Cases", "=SUM(D9:D12)", "0", "15803D"),
        ("G4", "Failed / Blocked", "=SUM(E9:E12)+SUM(F9:F12)", "0", "B91C1C"),
        ("I4", "Overall Pass %", "=IFERROR(E5/C5,0)", "0.0%", "1E3A8A"),
    ]
    for col_start, label, formula, num_fmt, accent in kpis:
        c_idx = openpyxl.utils.column_index_from_string(col_start[0])
        col2 = get_column_letter(c_idx + 1)
        ws.merge_cells(f"{col_start[0]}4:{col2}4")
        ws.merge_cells(f"{col_start[0]}5:{col2}5")
        lbl = ws[f"{col_start[0]}4"]
        lbl.value = label
        lbl.font = Font(name="Calibri", size=10, bold=True, color="FFFFFF")
        lbl.fill = PatternFill("solid", fgColor=accent)
        lbl.alignment = Alignment(horizontal="center", vertical="center")

        val = ws[f"{col_start[0]}5"]
        val.value = formula
        val.font = Font(name="Calibri", size=16, bold=True, color=accent)
        val.fill = PatternFill("solid", fgColor="F8FAFC")
        val.alignment = Alignment(horizontal="center", vertical="center")
        val.number_format = num_fmt
        for r in (4, 5):
            for ci in (c_idx, c_idx + 1):
                ws.cell(row=r, column=ci).border = THIN_BORDER
    ws.row_dimensions[4].height = 22
    ws.row_dimensions[5].height = 30

    headers = [
        "Testing Category",
        "Total Cases",
        "Executed",
        "Passed",
        "Failed",
        "Blocked",
        "Not Executed",
        "Execution Progress %",
        "Pass Percentage %",
        "Progress Indicator",
    ]
    ws.row_dimensions[7].height = 12
    ws.row_dimensions[8].height = 28
    for c_idx, h in enumerate(headers, start=1):
        c = ws.cell(row=8, column=c_idx, value=h)
        c.font = HEADER_FONT
        c.fill = HEADER_FILL
        c.alignment = Alignment(horizontal="center", vertical="center", wrap_text=True)
        c.border = THIN_BORDER

    for offset, sname in enumerate(sheet_names):
        r = 9 + offset
        qname = f"'{sname}'"
        ws.cell(row=r, column=1, value=sname).font = BOLD_FONT
        ws.cell(row=r, column=2, value=f"=COUNTA({qname}!A2:A301)")
        ws.cell(row=r, column=3, value=f"=D{r}+E{r}")
        ws.cell(row=r, column=4, value=f'=COUNTIF({qname}!K2:K301,"Passed")')
        ws.cell(row=r, column=5, value=f'=COUNTIF({qname}!K2:K301,"Failed")')
        ws.cell(row=r, column=6, value=f'=COUNTIF({qname}!K2:K301,"Blocked")')
        ws.cell(row=r, column=7, value=f'=COUNTIF({qname}!K2:K301,"Not Executed")')
        c_prog = ws.cell(row=r, column=8, value=f"=IFERROR(C{r}/B{r},0)")
        c_prog.number_format = "0.0%"
        c_pass = ws.cell(row=r, column=9, value=f"=IFERROR(D{r}/C{r},0)")
        c_pass.number_format = "0.0%"
        ws.cell(row=r, column=10, value=f'=REPT("█",ROUND(H{r}*10,0))&REPT("░",10-ROUND(H{r}*10,0))')
        for ci in range(1, 11):
            cell = ws.cell(row=r, column=ci)
            cell.border = THIN_BORDER
            if ci > 1:
                cell.alignment = Alignment(horizontal="center", vertical="center")
        ws.row_dimensions[r].height = 24

    ws.cell(row=13, column=1, value="TOTAL SUITE").font = BOLD_FONT
    for ci, col_l in enumerate(["B", "C", "D", "E", "F", "G"], start=2):
        cell = ws.cell(row=13, column=ci, value=f"=SUM({col_l}9:{col_l}12)")
        cell.font = BOLD_FONT
    c13h = ws.cell(row=13, column=8, value="=IFERROR(C13/B13,0)")
    c13h.number_format = "0.0%"
    c13h.font = BOLD_FONT
    c13i = ws.cell(row=13, column=9, value="=IFERROR(D13/C13,0)")
    c13i.number_format = "0.0%"
    c13i.font = BOLD_FONT
    ws.cell(row=13, column=10, value='=REPT("█",ROUND(H13*10,0))&REPT("░",10-ROUND(H13*10,0))').font = BOLD_FONT
    for ci in range(1, 11):
        c = ws.cell(row=13, column=ci)
        c.fill = PatternFill("solid", fgColor="E2E8F0")
        c.border = THIN_BORDER
        if ci > 1:
            c.alignment = Alignment(horizontal="center", vertical="center")
    ws.row_dimensions[13].height = 26

    ws.row_dimensions[15].height = 24
    sub_headers = ["Priority / Severity Level", "Mobile Priority", "Website Priority", "Security Priority", "Performance Priority", "Total Priority", "Total Severity"]
    for ci, h in enumerate(sub_headers, start=1):
        c = ws.cell(row=15, column=ci, value=h)
        c.font = HEADER_FONT
        c.fill = PatternFill("solid", fgColor="1E293B")
        c.alignment = Alignment(horizontal="center", vertical="center", wrap_text=True)
        c.border = THIN_BORDER

    levels = ["Critical", "High", "Medium", "Low"]
    for idx_l, lvl in enumerate(levels):
        r = 16 + idx_l
        ws.cell(row=r, column=1, value=lvl).font = BOLD_FONT
        for s_idx, sname in enumerate(sheet_names):
            ws.cell(row=r, column=2 + s_idx, value=f"=COUNTIF('{sname}'!L2:L301,\"{lvl}\")")
        ws.cell(row=r, column=6, value=f"=SUM(B{r}:E{r})").font = BOLD_FONT
        sev_terms = "+".join([f"COUNTIF('{sn}'!M2:M301,\"{lvl}\")" for sn in sheet_names])
        ws.cell(row=r, column=7, value=f"={sev_terms}").font = BOLD_FONT
        for ci in range(1, 8):
            cell = ws.cell(row=r, column=ci)
            cell.border = THIN_BORDER
            if ci > 1:
                cell.alignment = Alignment(horizontal="center", vertical="center")
        ws.row_dimensions[r].height = 22

    dash_widths = {1: 30, 2: 15, 3: 15, 4: 15, 5: 15, 6: 15, 7: 16, 8: 22, 9: 20, 10: 20}
    for col_idx, w in dash_widths.items():
        ws.column_dimensions[get_column_letter(col_idx)].width = w
    ws.freeze_panes = "A9"


def validate_cases(all_suites: Dict[str, List[Dict[str, str]]]) -> None:
    seen_ids = set()
    total = 0
    for sheet_name, rows in all_suites.items():
        assert len(rows) == 300, f"{sheet_name}: expected 300 rows, got {len(rows)}"
        seen_scenarios = set()
        for row in rows:
            cid = row["Test Case ID"]
            assert cid not in seen_ids, f"Duplicate Test Case ID found: {cid}"
            seen_ids.add(cid)
            assert row["Execution Status"] in VALID_STATUSES, f"{cid}: invalid status {row['Execution Status']}"
            scen_key = row["Test Scenario"].strip().lower()
            assert scen_key not in seen_scenarios, f"Duplicate scenario in {sheet_name}: {row['Test Scenario']}"
            seen_scenarios.add(scen_key)
            for req_col in COLUMNS:
                assert req_col in row, f"{cid} missing column {req_col}"
            total += 1
    assert total == 1200, f"Expected 1200 total cases, got {total}"
    assert len(seen_ids) == 1200, "Unique ID count mismatch"


def validate_workbook_file(xlsx_path: Path) -> Dict[str, Any]:
    wb = openpyxl.load_workbook(xlsx_path, data_only=False)
    expected_sheets = [
        "Mobile Application Testing",
        "Website Testing",
        "Security Testing",
        "Load and Performance Testing",
        "Summary Dashboard",
    ]
    assert wb.sheetnames == expected_sheets, f"Unexpected sheetnames: {wb.sheetnames}"

    seen_ids = set()
    summary: Dict[str, Dict[str, int]] = {}
    for sname in expected_sheets[:4]:
        ws = wb[sname]
        assert ws.max_row == 301, f"{sname}: expected 301 rows (1 header + 300 cases), got {ws.max_row}"
        headers = [ws.cell(1, c).value for c in range(1, len(COLUMNS) + 1)]
        assert headers == COLUMNS, f"{sname}: column mismatch {headers}"
        counts = {"Passed": 0, "Failed": 0, "Blocked": 0, "Not Executed": 0}
        for r in range(2, 302):
            cid = ws.cell(r, 1).value
            status = ws.cell(r, 11).value
            assert cid not in seen_ids, f"Duplicate ID {cid}"
            seen_ids.add(cid)
            assert status in VALID_STATUSES, f"{cid}: invalid status '{status}'"
            counts[status] += 1
        summary[sname] = counts
    assert len(seen_ids) == 1200, f"Expected 1200 unique IDs, got {len(seen_ids)}"

    dash = wb["Summary Dashboard"]
    assert str(dash["A5"].value).startswith("=SUM("), "Dashboard A5 formula missing"
    assert str(dash["I5"].value).startswith("=IFERROR("), "Dashboard I5 formula missing"
    return summary


def generate_workbook(output_path: Path = OUTPUT_XLSX) -> Path:
    suites = {
        "Mobile Application Testing": build_mobile_cases(),
        "Website Testing": build_website_cases(),
        "Security Testing": build_security_cases(),
        "Load and Performance Testing": build_performance_cases(),
    }
    ci_ev = _load_ci_evidence()
    for sname, rows in suites.items():
        _apply_ledger_updates(sname, rows, ci_ev)
    validate_cases(suites)

    output_path.parent.mkdir(parents=True, exist_ok=True)
    if output_path.exists():
        # Update existing workbook directly to preserve formatting, validations, columns, IDs, and Summary Dashboard
        wb = openpyxl.load_workbook(output_path)
        expected = list(suites.keys()) + ["Summary Dashboard"]
        if wb.sheetnames == expected:
            for sname, rows in suites.items():
                ws = wb[sname]
                _update_existing_sheet_rows(ws, {r["Test Case ID"]: r for r in rows})
            wb["Summary Dashboard"]["A2"].value = (
                "Formula-Driven Live QA Metrics | 1,200 Unique Test Cases "
                "(Mobile Appium 300 | Website Selenium 300 | Vulnerability 300 | Load 300)"
            )
            wb.save(output_path)
            return output_path

    wb = openpyxl.Workbook()
    default_ws = wb.active
    for sheet_name, rows in suites.items():
        ws = wb.create_sheet(title=sheet_name)
        _style_test_sheet(ws, rows)
    wb.remove(default_ws)
    _build_summary_dashboard(wb, list(suites.keys()))
    wb.save(output_path)
    return output_path


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description="Update and validate Complete_Software_Testing_Suite.xlsx (1,200 cases)")
    parser.add_argument("--validate-only", action="store_true", help="Only validate existing workbook without writing")
    parser.add_argument("--output", type=Path, default=OUTPUT_XLSX, help="Target xlsx path")
    args = parser.parse_args()

    if args.validate_only:
        stats = validate_workbook_file(args.output)
        print("Validated 1,200-case workbook cleanly:", json.dumps(stats, indent=2))
    else:
        out = generate_workbook(args.output)
        stats = validate_workbook_file(out)
        print(f"Updated 1,200-case workbook cleanly at: {out}")
        print(json.dumps(stats, indent=2))
