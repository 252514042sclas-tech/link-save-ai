"""
Shared Multi-Format Test & Security/Performance Report Generator
Emits HTML, JSON, JUnit XML, CSV, and Excel summary reports into testing/*/reports/
while redacting sensitive tokens, passwords, and authorization headers.
"""

from __future__ import annotations

import csv
import datetime
import html
import json
import re
import xml.etree.ElementTree as ET
from dataclasses import asdict, dataclass, field
from pathlib import Path
from typing import Any, Dict, List, Optional

try:
    import openpyxl
    from openpyxl.styles import Alignment, Font, PatternFill
except ImportError:  # pragma: no cover
    openpyxl = None  # type: ignore

SECRET_PATTERNS = [
    re.compile(r"(Bearer\s+)[A-Za-z0-9._\-]{10,}", re.IGNORECASE),
    re.compile(r'("?(?:password|token|auth_token|reset_grant|otp|secret|api_key)"?\s*:\s*")([^"]+)(")', re.IGNORECASE),
]


def redact_secrets(text: str) -> str:
    if not text:
        return ""
    masked = text
    masked = SECRET_PATTERNS[0].sub(r"\1[REDACTED]", masked)
    masked = SECRET_PATTERNS[1].sub(r"\1[REDACTED]\3", masked)
    return masked


@dataclass
class CaseResult:
    test_id: str
    title: str
    module: str
    status: str  # Passed | Failed | Blocked | Not Executed | Skipped
    duration_ms: float = 0.0
    execution_mode: str = "Automated"  # Automated | Manual | Hybrid
    details: str = ""
    error_message: str = ""
    evidence: str = ""
    severity: str = "Info"
    metrics: Dict[str, Any] = field(default_factory=dict)


@dataclass
class SuiteReport:
    suite_name: str
    platform: str
    environment: str
    started_at: str
    finished_at: str
    duration_seconds: float
    results: List[CaseResult] = field(default_factory=list)
    recommendations: List[str] = field(default_factory=list)
    metadata: Dict[str, Any] = field(default_factory=dict)

    def summary_counts(self) -> Dict[str, Any]:
        total = len(self.results)
        passed = sum(1 for r in self.results if r.status == "Passed")
        failed = sum(1 for r in self.results if r.status == "Failed")
        blocked = sum(1 for r in self.results if r.status == "Blocked")
        skipped = sum(1 for r in self.results if r.status in ("Skipped", "Not Executed"))
        executed = passed + failed
        pass_pct = round((passed / executed) * 100.0, 2) if executed > 0 else 0.0
        return {
            "total": total,
            "executed": executed,
            "passed": passed,
            "failed": failed,
            "blocked": blocked,
            "not_executed": skipped,
            "pass_percentage": pass_pct,
        }


def write_all_report_formats(report: SuiteReport, output_dir: Path, prefix: str) -> Dict[str, str]:
    output_dir.mkdir(parents=True, exist_ok=True)
    summary = report.summary_counts()
    artifacts: Dict[str, str] = {}

    # 1. JSON
    json_path = output_dir / f"{prefix}.json"
    payload = {
        "suite_name": report.suite_name,
        "platform": report.platform,
        "environment": report.environment,
        "started_at": report.started_at,
        "finished_at": report.finished_at,
        "duration_seconds": round(report.duration_seconds, 3),
        "summary": summary,
        "metadata": report.metadata,
        "recommendations": report.recommendations,
        "results": [
            {
                **asdict(r),
                "details": redact_secrets(r.details),
                "error_message": redact_secrets(r.error_message),
            }
            for r in report.results
        ],
    }
    json_path.write_text(json.dumps(payload, indent=2), encoding="utf-8")
    artifacts["json"] = str(json_path)

    # 2. CSV
    csv_path = output_dir / f"{prefix}.csv"
    with csv_path.open("w", newline="", encoding="utf-8") as fh:
        writer = csv.writer(fh)
        writer.writerow([
            "Test ID", "Title", "Module", "Execution Mode", "Status",
            "Severity", "Duration (ms)", "Details", "Error Message", "Evidence",
        ])
        for r in report.results:
            writer.writerow([
                r.test_id,
                r.title,
                r.module,
                r.execution_mode,
                r.status,
                r.severity,
                round(r.duration_ms, 2),
                redact_secrets(r.details),
                redact_secrets(r.error_message),
                r.evidence,
            ])
    artifacts["csv"] = str(csv_path)

    # 3. JUnit XML
    xml_path = output_dir / f"{prefix}.xml"
    testsuite = ET.Element("testsuite", {
        "name": report.suite_name,
        "tests": str(summary["total"]),
        "failures": str(summary["failed"]),
        "skipped": str(summary["not_executed"] + summary["blocked"]),
        "time": f"{report.duration_seconds:.3f}",
        "timestamp": report.started_at,
    })
    for r in report.results:
        tc = ET.SubElement(testsuite, "testcase", {
            "classname": f"{report.platform}.{r.module}",
            "name": f"{r.test_id} - {r.title}",
            "time": f"{r.duration_ms / 1000.0:.3f}",
        })
        if r.status == "Failed":
            fail = ET.SubElement(tc, "failure", {"message": redact_secrets(r.error_message or "Assertion failed")})
            fail.text = redact_secrets(r.details)
        elif r.status in ("Skipped", "Not Executed", "Blocked"):
            ET.SubElement(tc, "skipped", {"message": r.status + (f": {redact_secrets(r.details)}" if r.details else "")})
    ET.ElementTree(testsuite).write(xml_path, encoding="utf-8", xml_declaration=True)
    artifacts["junit_xml"] = str(xml_path)

    # 4. HTML
    html_path = output_dir / f"{prefix}.html"
    rows_html = "\n".join(
        f"<tr>"
        f"<td><code>{html.escape(r.test_id)}</code></td>"
        f"<td>{html.escape(r.module)}</td>"
        f"<td>{html.escape(r.title)}</td>"
        f"<td>{html.escape(r.execution_mode)}</td>"
        f"<td class='status-{html.escape(r.status.lower().replace(' ', '-'))}'>{html.escape(r.status)}</td>"
        f"<td>{html.escape(r.severity)}</td>"
        f"<td>{r.duration_ms:.1f} ms</td>"
        f"<td>{html.escape(redact_secrets(r.details or r.error_message))}</td>"
        f"</tr>"
        for r in report.results
    )
    recs_html = "".join(f"<li>{html.escape(rec)}</li>" for rec in report.recommendations) or "<li>No action required.</li>"
    html_doc = f"""<!DOCTYPE html>
<html lang="en">
<head>
  <meta charset="utf-8" />
  <title>{html.escape(report.suite_name)} - LinkSafe AI QA Report</title>
  <style>
    body {{ font-family: -apple-system, BlinkMacSystemFont, 'Segoe UI', sans-serif; margin: 24px; background: #f8fafc; color: #0f172a; }}
    .card {{ background: #fff; border: 1px solid #e2e8f0; border-radius: 10px; padding: 18px; margin-bottom: 18px; }}
    .grid {{ display: grid; grid-template-columns: repeat(auto-fit, minmax(130px, 1fr)); gap: 10px; }}
    .stat {{ background: #f1f5f9; border-radius: 8px; padding: 12px; text-align: center; }}
    .stat strong {{ display: block; font-size: 20px; }}
    table {{ width: 100%; border-collapse: collapse; font-size: 13px; }}
    th, td {{ border-bottom: 1px solid #e2e8f0; padding: 8px 10px; text-align: left; vertical-align: top; }}
    th {{ background: #0f172a; color: #fff; position: sticky; top: 0; }}
    .status-passed {{ color: #15803d; font-weight: 700; }}
    .status-failed {{ color: #b91c1c; font-weight: 700; }}
    .status-blocked {{ color: #b45309; font-weight: 700; }}
    .status-not-executed, .status-skipped {{ color: #64748b; }}
  </style>
</head>
<body>
  <div class="card">
    <h1>{html.escape(report.suite_name)}</h1>
    <p><strong>Platform:</strong> {html.escape(report.platform)} | <strong>Environment:</strong> {html.escape(report.environment)} | <strong>Duration:</strong> {report.duration_seconds:.2f}s | <strong>Generated:</strong> {html.escape(report.finished_at)}</p>
    <div class="grid">
      <div class="stat"><span>Total</span><strong>{summary['total']}</strong></div>
      <div class="stat"><span>Executed</span><strong>{summary['executed']}</strong></div>
      <div class="stat"><span>Passed</span><strong>{summary['passed']}</strong></div>
      <div class="stat"><span>Failed</span><strong>{summary['failed']}</strong></div>
      <div class="stat"><span>Blocked</span><strong>{summary['blocked']}</strong></div>
      <div class="stat"><span>Not Executed</span><strong>{summary['not_executed']}</strong></div>
      <div class="stat"><span>Pass Rate</span><strong>{summary['pass_percentage']}%</strong></div>
    </div>
  </div>
  <div class="card">
    <h2>Recommendations</h2>
    <ul>{recs_html}</ul>
  </div>
  <div class="card">
    <h2>Detailed Execution Results</h2>
    <table>
      <thead><tr><th>ID</th><th>Module</th><th>Title</th><th>Mode</th><th>Status</th><th>Severity</th><th>Duration</th><th>Details / Error</th></tr></thead>
      <tbody>{rows_html}</tbody>
    </table>
  </div>
</body>
</html>
"""
    html_path.write_text(html_doc, encoding="utf-8")
    artifacts["html"] = str(html_path)

    # 5. Excel Summary
    if openpyxl is not None:
        xlsx_path = output_dir / f"{prefix}.xlsx"
        wb = openpyxl.Workbook()
        ws = wb.active
        ws.title = "Execution Report"
        headers = ["Test ID", "Module", "Title", "Mode", "Status", "Severity", "Duration (ms)", "Details", "Error", "Evidence"]
        ws.append(headers)
        for cell in ws[1]:
            cell.font = Font(bold=True, color="FFFFFF")
            cell.fill = PatternFill("solid", fgColor="0F172A")
            cell.alignment = Alignment(horizontal="center")
        for r in report.results:
            ws.append([
                r.test_id, r.module, r.title, r.execution_mode, r.status,
                r.severity, round(r.duration_ms, 2), redact_secrets(r.details),
                redact_secrets(r.error_message), r.evidence,
            ])
        ws.freeze_panes = "A2"
        wb.save(xlsx_path)
        artifacts["excel"] = str(xlsx_path)

    return artifacts


def utc_now_iso() -> str:
    return datetime.datetime.now(datetime.timezone.utc).isoformat(timespec="seconds")
