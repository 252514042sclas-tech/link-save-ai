"""
Runs Mobile QA automation (Gradle unit tests + API Contract parity + Appium UI if attached)
and exports unified HTML, JSON, JUnit XML, CSV, and Excel reports to testing/mobile/reports/.
"""

from __future__ import annotations

import argparse
import os
import subprocess
import sys
import time
import xml.etree.ElementTree as ET
from pathlib import Path

TESTING_ROOT = Path(__file__).resolve().parents[1]
sys.path.insert(0, str(TESTING_ROOT))
from shared_reporter import CaseResult, SuiteReport, utc_now_iso, write_all_report_formats  # noqa: E402


def main() -> int:
    parser = argparse.ArgumentParser(description="Run LinkSafe AI Mobile QA Suite")
    parser.add_argument("--contracts-only", action="store_true", help="Skip Gradle build/Appium if needed")
    args = parser.parse_args()

    started_at = utc_now_iso()
    t0 = time.perf_counter()

    reports_dir = Path(__file__).resolve().parent / "reports"
    reports_dir.mkdir(parents=True, exist_ok=True)
    raw_xml = reports_dir / "pytest-mobile-raw.xml"
    raw_html = reports_dir / "pytest-mobile-raw.html"

    pytest_cmd = [
        sys.executable,
        "-m",
        "pytest",
        str(Path(__file__).resolve().parent / "tests"),
        f"--junitxml={raw_xml}",
        f"--html={raw_html}",
        "--self-contained-html",
        "-v",
    ]
    if args.contracts_only:
        pytest_cmd.extend(["-m", "contracts"])

    env = os.environ.copy()
    env["PYTHONPATH"] = str(TESTING_ROOT) + os.pathsep + env.get("PYTHONPATH", "")
    proc = subprocess.run(pytest_cmd, cwd=str(TESTING_ROOT), env=env)
    duration = time.perf_counter() - t0
    finished_at = utc_now_iso()

    results = []
    if raw_xml.exists():
        root = ET.parse(raw_xml).getroot()
        for idx, tc in enumerate(root.findall(".//testcase"), start=1):
            name = tc.attrib.get("name", f"test_{idx}")
            dur_ms = float(tc.attrib.get("time", 0.0)) * 1000.0
            failure = tc.find("failure")
            error = tc.find("error")
            skipped = tc.find("skipped")
            if failure is not None or error is not None:
                status = "Failed"
                err_msg = (failure if failure is not None else error).attrib.get("message", "Test failed")
                details = (failure if failure is not None else error).text or ""
            elif skipped is not None:
                status = "Skipped"
                err_msg = ""
                details = skipped.attrib.get("message", "Skipped (environment unavailable)")
            else:
                status = "Passed"
                err_msg = ""
                details = "Automated execution passed"

            mode = "Automated" if "appium" not in name else ("Skipped" if status == "Skipped" else "Automated")
            results.append(
                CaseResult(
                    test_id=f"MOB-AUTO-{idx:02d}",
                    title=name,
                    module=tc.attrib.get("classname", "mobile.tests"),
                    status=status,
                    duration_ms=dur_ms,
                    execution_mode=mode,
                    details=details[:400],
                    error_message=err_msg[:300],
                    evidence=str(raw_html.name),
                    severity="High" if status == "Failed" else "Info",
                )
            )

    report = SuiteReport(
        suite_name="LinkSafe AI - Mobile Application QA Execution Report",
        platform="Android (Kotlin / Jetpack Compose + Backend Contracts)",
        environment=os.getenv("LINKSAFE_API_BASE_URL", "http://127.0.0.1/linksafe_api"),
        started_at=started_at,
        finished_at=finished_at,
        duration_seconds=duration,
        results=results,
        recommendations=[
            "Run Appium UiAutomator2 server with an attached Android emulator/device for UI E2E coverage.",
            "Review app/build/test-results/testDebugUnitTest/ for detailed Kotlin JUnit4 assertions.",
        ],
    )
    artifacts = write_all_report_formats(report, reports_dir, "mobile_suite_report")
    print("Mobile reports generated:", artifacts)
    return proc.returncode


if __name__ == "__main__":
    raise SystemExit(main())
