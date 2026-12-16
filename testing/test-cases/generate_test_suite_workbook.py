"""
Generates LinkSafe AI Complete_Software_Testing_Suite.xlsx (1,200 unique test cases across 5 worksheets).

Worksheets:
1. Mobile Application Testing (MOB-001 to MOB-300)
2. Website Testing (WEB-001 to WEB-300)
3. Security Testing (SEC-001 to SEC-300)
4. Load and Performance Testing (PERF-001 to PERF-300)
5. Summary Dashboard (Excel formula-driven metrics, pass %, progress, category breakdowns)
"""

from __future__ import annotations

import sys
from pathlib import Path
from typing import Dict, List

import openpyxl
from openpyxl.formatting.rule import CellIsRule
from openpyxl.styles import Alignment, Border, Font, PatternFill, Side
from openpyxl.utils import get_column_letter
from openpyxl.worksheet.datavalidation import DataValidation

sys.path.insert(0, str(Path(__file__).resolve().parent))
from catalogs import COLUMNS  # noqa: E402
from catalogs.mobile_cases import build_mobile_cases  # noqa: E402
from catalogs.performance_cases import build_performance_cases  # noqa: E402
from catalogs.security_cases import build_security_cases  # noqa: E402
from catalogs.website_cases import build_website_cases  # noqa: E402

OUTPUT_XLSX = Path(__file__).resolve().parent / "Complete_Software_Testing_Suite.xlsx"

COLUMN_WIDTHS = {
    1: 15,   # Test Case ID
    2: 26,   # Platform
    3: 26,   # Module
    4: 20,   # Testing Type
    5: 44,   # Test Scenario
    6: 28,   # Preconditions
    7: 44,   # Test Steps
    8: 32,   # Test Data
    9: 44,   # Expected Result
    10: 26,  # Actual Result
    11: 18,  # Execution Status
    12: 14,  # Priority
    13: 14,  # Severity
    14: 24,  # Automation Status
    15: 26,  # Evidence Reference
    16: 24,  # Remarks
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

    # Dropdown Validations
    dv_status = DataValidation(
        type="list",
        formula1='"Not Executed,Passed,Failed,Blocked,Skipped"',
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

    # Conditional Formatting
    status_rules = [
        ('"Passed"', "DCFCE7", "166534"),
        ('"Failed"', "FEE2E2", "991B1B"),
        ('"Blocked"', "FEF3C7", "92400E"),
        ('"Not Executed"', "F1F5F9", "475569"),
        ('"Skipped"', "E2E8F0", "334155"),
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


def _build_summary_dashboard(wb: openpyxl.Workbook, sheet_names: List[str]) -> None:
    ws = wb.create_sheet(title="Summary Dashboard")
    ws.views.sheetView[0].showGridLines = True

    # Title Banner
    ws.merge_cells("A1:J1")
    title = ws["A1"]
    title.value = "LinkSafe AI - Complete Software Testing Suite Summary Dashboard"
    title.font = Font(name="Calibri", size=16, bold=True, color="FFFFFF")
    title.fill = HEADER_FILL
    title.alignment = Alignment(horizontal="center", vertical="center")
    ws.row_dimensions[1].height = 34

    ws.merge_cells("A2:J2")
    sub = ws["A2"]
    sub.value = "Formula-Driven Live QA Metrics | 1,200 Unique Test Cases (Mobile 300 | Website 300 | Security 300 | Performance 300)"
    sub.font = Font(name="Calibri", size=10, italic=True, color="334155")
    sub.fill = PatternFill("solid", fgColor="E2E8F0")
    sub.alignment = Alignment(horizontal="center", vertical="center")
    ws.row_dimensions[2].height = 22

    # Top KPI Block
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

    # Category-wise Breakdown Table (Row 8 header, Rows 9..12 sheets, Row 13 Totals)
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
        ws.cell(row=r, column=2, value=f'=COUNTA({qname}!A2:A301)')
        ws.cell(row=r, column=3, value=f'=D{r}+E{r}')
        ws.cell(row=r, column=4, value=f'=COUNTIF({qname}!K2:K301,"Passed")')
        ws.cell(row=r, column=5, value=f'=COUNTIF({qname}!K2:K301,"Failed")')
        ws.cell(row=r, column=6, value=f'=COUNTIF({qname}!K2:K301,"Blocked")')
        ws.cell(row=r, column=7, value=f'=COUNTIF({qname}!K2:K301,"Not Executed")')
        c_prog = ws.cell(row=r, column=8, value=f'=IFERROR(C{r}/B{r},0)')
        c_prog.number_format = "0.0%"
        c_pass = ws.cell(row=r, column=9, value=f'=IFERROR(D{r}/C{r},0)')
        c_pass.number_format = "0.0%"
        ws.cell(row=r, column=10, value=f'=REPT("█",ROUND(H{r}*10,0))&REPT("░",10-ROUND(H{r}*10,0))')
        for ci in range(1, 11):
            cell = ws.cell(row=r, column=ci)
            cell.border = THIN_BORDER
            if ci > 1:
                cell.alignment = Alignment(horizontal="center", vertical="center")
        ws.row_dimensions[r].height = 24

    # Row 13 Totals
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

    # Priority & Severity Matrix (Rows 16..21)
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
            ws.cell(row=r, column=2 + s_idx, value=f'=COUNTIF(\'{sname}\'!L2:L301,"{lvl}")')
        ws.cell(row=r, column=6, value=f"=SUM(B{r}:E{r})").font = BOLD_FONT
        sev_terms = "+".join([f'COUNTIF(\'{sn}\'!M2:M301,"{lvl}")' for sn in sheet_names])
        ws.cell(row=r, column=7, value=f"={sev_terms}").font = BOLD_FONT
        for ci in range(1, 8):
            cell = ws.cell(row=r, column=ci)
            cell.border = THIN_BORDER
            if ci > 1:
                cell.alignment = Alignment(horizontal="center", vertical="center")
        ws.row_dimensions[r].height = 22

    # Column widths for Summary Dashboard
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
            assert row["Execution Status"] == "Not Executed", f"{cid} must start Not Executed"
            scen_key = row["Test Scenario"].strip().lower()
            assert scen_key not in seen_scenarios, f"Duplicate scenario in {sheet_name}: {row['Test Scenario']}"
            seen_scenarios.add(scen_key)
            for req_col in COLUMNS:
                assert req_col in row, f"{cid} missing column {req_col}"
            total += 1
    assert total == 1200, f"Expected 1200 total cases, got {total}"
    assert len(seen_ids) == 1200, "Unique ID count mismatch"


def generate_workbook() -> Path:
    suites = {
        "Mobile Application Testing": build_mobile_cases(),
        "Website Testing": build_website_cases(),
        "Security Testing": build_security_cases(),
        "Load and Performance Testing": build_performance_cases(),
    }
    validate_cases(suites)

    wb = openpyxl.Workbook()
    # Remove default sheet after creating named worksheets
    default_ws = wb.active
    for sheet_name, rows in suites.items():
        ws = wb.create_sheet(title=sheet_name)
        _style_test_sheet(ws, rows)
    wb.remove(default_ws)

    _build_summary_dashboard(wb, list(suites.keys()))
    OUTPUT_XLSX.parent.mkdir(parents=True, exist_ok=True)
    wb.save(OUTPUT_XLSX)
    return OUTPUT_XLSX


if __name__ == "__main__":
    out = generate_workbook()
    print(f"Generated workbook successfully at: {out}")
