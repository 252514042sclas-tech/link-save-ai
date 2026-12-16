"""
Unified Security & Vulnerability Suite Runner (SAST + SCA + Safe Local Dynamic API Audit).
Generates HTML, JSON, JUnit XML, CSV, and Excel reports in testing/security/reports/.
"""

from __future__ import annotations

import os
import sys
import time
from pathlib import Path

SECURITY_DIR = Path(__file__).resolve().parent
TESTING_ROOT = SECURITY_DIR.parents[1]
sys.path.insert(0, str(TESTING_ROOT))
sys.path.insert(0, str(SECURITY_DIR))

from shared_reporter import SuiteReport, utc_now_iso, write_all_report_formats  # noqa: E402
from api_security_audit import run_dynamic_api_security_checks  # noqa: E402
from static_security_audit import run_static_security_checks  # noqa: E402


def main() -> int:
    started_at = utc_now_iso()
    t0 = time.perf_counter()

    static_results = run_static_security_checks()
    dynamic_results, findings = run_dynamic_api_security_checks()
    all_results = static_results + dynamic_results

    duration = time.perf_counter() - t0
    finished_at = utc_now_iso()

    recommendations = findings + [
        "Set X-Content-Type-Options: nosniff, X-Frame-Options: DENY, and CSP in Apache/Nginx virtual host before internet exposure.",
        "Restrict Access-Control-Allow-Origin from '*' to your explicit website domain in production.",
        "Also verify legacy single-token fallback (users.auth_token) rotation during logout for defense-in-depth.",
    ]

    report = SuiteReport(
        suite_name="LinkSafe AI - Security & Vulnerability Audit Report",
        platform="Full Stack (PHP API + FastAPI ONNX + React + Android Manifest)",
        environment=os.getenv("LINKSAFE_API_BASE_URL", "http://127.0.0.1/linksafe_api"),
        started_at=started_at,
        finished_at=finished_at,
        duration_seconds=duration,
        results=all_results,
        recommendations=recommendations,
        metadata={"findings_count": len(findings), "safe_local_only": True},
    )
    reports_dir = TESTING_ROOT / "security" / "reports"
    artifacts = write_all_report_formats(report, reports_dir, "security_audit_report")
    print("Security audit reports:", artifacts)
    summary = report.summary_counts()
    print("Security Summary:", summary)
    return 1 if summary["failed"] > 0 else 0


if __name__ == "__main__":
    raise SystemExit(main())
