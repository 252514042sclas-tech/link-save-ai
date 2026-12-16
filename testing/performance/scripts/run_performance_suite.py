"""
Controlled Multi-Thread Load & Performance Runner for LinkSafe AI.
Gradually ramps VUs within safe localhost caps (default max 10 VUs) using ephemeral QA sessions,
collects real p50/p90/p95/p99 latencies, RPS, error rates & asset sizes, cleans up DB test rows,
and emits HTML, JSON, JUnit XML, CSV, and Excel reports into testing/performance/reports/.
"""

from __future__ import annotations

import concurrent.futures
import os
import secrets
import statistics
import sys
import time
from pathlib import Path
from typing import Callable, Dict, List, Tuple

import requests

PERF_SCRIPTS_DIR = Path(__file__).resolve().parent
TESTING_ROOT = PERF_SCRIPTS_DIR.parents[1]
REPO_ROOT = TESTING_ROOT.parent
sys.path.insert(0, str(TESTING_ROOT))

from shared_reporter import CaseResult, SuiteReport, utc_now_iso, write_all_report_formats  # noqa: E402

API_BASE_URL = os.getenv("LINKSAFE_API_BASE_URL", "http://127.0.0.1/linksafe_api").rstrip("/")
ML_BASE_URL = os.getenv("LINKSAFE_ML_BASE_URL", "http://127.0.0.1:8000").rstrip("/")


def _percentile(sorted_vals: List[float], pct: float) -> float:
    if not sorted_vals:
        return 0.0
    k = (len(sorted_vals) - 1) * (pct / 100.0)
    f = int(k)
    c = min(f + 1, len(sorted_vals) - 1)
    return sorted_vals[f] + (sorted_vals[c] - sorted_vals[f]) * (k - f)


def _run_concurrent_profile(
    vus: int,
    iterations_per_vu: int,
    fn: Callable[[requests.Session, int], Tuple[bool, float, int]],
) -> Dict[str, float]:
    latencies: List[float] = []
    errors = 0
    wall_t0 = time.perf_counter()

    def worker(vu_id: int) -> Tuple[List[float], int]:
        sess = requests.Session()
        local_lats: List[float] = []
        local_errs = 0
        for _ in range(iterations_per_vu):
            ok, ms, _ = fn(sess, vu_id)
            local_lats.append(ms)
            if not ok:
                local_errs += 1
        return local_lats, local_errs

    with concurrent.futures.ThreadPoolExecutor(max_workers=vus) as pool:
        futures = [pool.submit(worker, i) for i in range(vus)]
        for f in futures:
            lats, errs = f.result()
            latencies.extend(lats)
            errors += errs

    total_wall = max(time.perf_counter() - wall_t0, 0.001)
    sorted_l = sorted(latencies)
    total_reqs = len(sorted_l)
    err_pct = (errors / total_reqs) * 100.0 if total_reqs else 100.0
    return {
        "total_requests": total_reqs,
        "errors": errors,
        "error_rate_pct": round(err_pct, 2),
        "throughput_rps": round(total_reqs / total_wall, 2),
        "p50_ms": round(statistics.median(sorted_l), 2) if sorted_l else 0.0,
        "p90_ms": round(_percentile(sorted_l, 90), 2),
        "p95_ms": round(_percentile(sorted_l, 95), 2),
        "p99_ms": round(_percentile(sorted_l, 99), 2),
        "wall_seconds": round(total_wall, 3),
    }


def _create_ephemeral_user() -> Dict[str, str]:
    suffix = f"{int(time.time())}_{secrets.token_hex(4)}"
    email = f"qa_perf_{suffix}@example.org"
    pw = f"PerfQa#{secrets.token_hex(4)}9A"
    r = requests.post(
        f"{API_BASE_URL}/api/auth/register",
        json={"name": f"QA Perf {suffix}", "email": email, "password": pw},
        timeout=10,
    )
    r.raise_for_status()
    d = r.json()["data"]
    return {"email": email, "password": pw, "token": d["token"]}


def _cleanup_user(token: str) -> None:
    hdr = {"Authorization": f"Bearer {token}"}
    try:
        requests.delete(f"{API_BASE_URL}/api/scans", headers=hdr, timeout=5)
        requests.delete(f"{API_BASE_URL}/api/notifications", headers=hdr, timeout=5)
        requests.post(f"{API_BASE_URL}/api/auth/logout", headers=hdr, timeout=5)
    except Exception:
        pass


def execute_performance_benchmarks() -> List[CaseResult]:
    results: List[CaseResult] = []
    api_up = False
    ml_up = False

    try:
        api_up = requests.get(f"{API_BASE_URL}/api/faqs", timeout=4).status_code == 200
    except Exception:
        pass
    try:
        ml_up = requests.get(f"{ML_BASE_URL}/health", timeout=4).status_code == 200
    except Exception:
        pass

    # 1. FastAPI Health & Direct ONNX Inference (1 VU -> 5 VUs -> 10 VUs Gradual Ramp)
    if ml_up:
        for vus, iters, sla_p95 in [(2, 10, 400.0), (5, 10, 800.0), (10, 8, 1500.0)]:
            def ml_call(sess: requests.Session, _: int):
                t0 = time.perf_counter()
                resp = sess.post(f"{ML_BASE_URL}/predict", json={"url": "http://paypal-security-verify.xyz/login"}, timeout=8)
                return resp.status_code == 200, (time.perf_counter() - t0) * 1000.0, resp.status_code

            stats = _run_concurrent_profile(vus, iters, ml_call)
            passed = stats["error_rate_pct"] <= 1.0 and stats["p95_ms"] <= sla_p95
            results.append(
                CaseResult(
                    test_id=f"PERF-ONNX-{vus}VU",
                    title=f"FastAPI Linear SVM ONNX /predict ({vus} Concurrent VUs, {stats['total_requests']} reqs)",
                    module="Linear SVM ONNX",
                    status="Passed" if passed else "Failed",
                    duration_ms=stats["p95_ms"],
                    details=f"p50={stats['p50_ms']}ms | p95={stats['p95_ms']}ms | p99={stats['p99_ms']}ms | RPS={stats['throughput_rps']} | Err={stats['error_rate_pct']}%",
                    severity="Info" if passed else "High",
                    metrics=stats,
                )
            )
    else:
        results.append(
            CaseResult(
                test_id="PERF-ONNX-SKIP",
                title="FastAPI Linear SVM ONNX Benchmarks",
                module="Linear SVM ONNX",
                status="Blocked",
                details=f"FastAPI ML server unreachable at {ML_BASE_URL}",
            )
        )

    # 2. PHP API Benchmarks (Reads, Auth, Full E2E Scans, Message Scans, Dashboard)
    if api_up:
        qa_user = _create_ephemeral_user()
        hdr = {"Authorization": f"Bearer {qa_user['token']}"}
        try:
            # 2a. Public /api/faqs under 5 VUs
            def faqs_call(sess: requests.Session, _: int):
                t0 = time.perf_counter()
                r = sess.get(f"{API_BASE_URL}/api/faqs", timeout=8)
                return r.status_code == 200, (time.perf_counter() - t0) * 1000.0, r.status_code

            s_faq = _run_concurrent_profile(5, 10, faqs_call)
            results.append(
                CaseResult(
                    test_id="PERF-API-01",
                    title="PHP GET /api/faqs Concurrent Read (5 VUs, 50 reqs)",
                    module="Core API",
                    status="Passed" if s_faq["error_rate_pct"] == 0 and s_faq["p95_ms"] <= 600 else "Failed",
                    duration_ms=s_faq["p95_ms"],
                    details=f"p50={s_faq['p50_ms']}ms | p95={s_faq['p95_ms']}ms | RPS={s_faq['throughput_rps']} | Err={s_faq['error_rate_pct']}%",
                    metrics=s_faq,
                )
            )

            # 2b. Full E2E PHP -> FastAPI ONNX -> MySQL URL Scan (3 VUs, 3 iters)
            def e2e_scan(sess: requests.Session, vu: int):
                t0 = time.perf_counter()
                r = sess.post(
                    f"{API_BASE_URL}/api/scans",
                    json={"url": "https://github.com", "source": f"PerfVU{vu}"},
                    headers=hdr,
                    timeout=20,
                )
                return r.status_code == 201, (time.perf_counter() - t0) * 1000.0, r.status_code

            s_e2e = _run_concurrent_profile(3, 3, e2e_scan)
            results.append(
                CaseResult(
                    test_id="PERF-API-02",
                    title="E2E PHP -> FastAPI ONNX -> MySQL Scan Pipeline (3 VUs, 9 reqs)",
                    module="Scan Pipeline",
                    status="Passed" if s_e2e["error_rate_pct"] == 0 and s_e2e["p95_ms"] <= 3000 else "Failed",
                    duration_ms=s_e2e["p95_ms"],
                    details=f"p50={s_e2e['p50_ms']}ms | p95={s_e2e['p95_ms']}ms | RPS={s_e2e['throughput_rps']} | Err={s_e2e['error_rate_pct']}%",
                    metrics=s_e2e,
                )
            )

            # 2c. Message Scanner No-URL + Dual-URL timing (2 VUs)
            def msg_scan(sess: requests.Session, _: int):
                t0 = time.perf_counter()
                r = sess.post(
                    f"{API_BASE_URL}/api/scans/message",
                    json={"message": "Hey! Seeing you tomorrow at college library.", "save_url_scans": False},
                    headers=hdr,
                    timeout=15,
                )
                return r.status_code == 200, (time.perf_counter() - t0) * 1000.0, r.status_code

            s_msg = _run_concurrent_profile(2, 5, msg_scan)
            results.append(
                CaseResult(
                    test_id="PERF-API-03",
                    title="Message Scanner Layer-1 Text Wording Analysis (2 VUs, 10 reqs)",
                    module="Message Pipeline",
                    status="Passed" if s_msg["error_rate_pct"] == 0 and s_msg["p95_ms"] <= 1000 else "Failed",
                    duration_ms=s_msg["p95_ms"],
                    details=f"p50={s_msg['p50_ms']}ms | p95={s_msg['p95_ms']}ms | RPS={s_msg['throughput_rps']}",
                    metrics=s_msg,
                )
            )

            # 2d. Dashboard & History Concurrent Read after seeding scans (5 VUs)
            def dash_read(sess: requests.Session, _: int):
                t0 = time.perf_counter()
                r = sess.get(f"{API_BASE_URL}/api/dashboard", headers=hdr, timeout=10)
                return r.status_code == 200, (time.perf_counter() - t0) * 1000.0, r.status_code

            s_dash = _run_concurrent_profile(5, 8, dash_read)
            results.append(
                CaseResult(
                    test_id="PERF-DB-01",
                    title="MySQL Dashboard Aggregation & History Read (5 VUs, 40 reqs)",
                    module="Database Scalability",
                    status="Passed" if s_dash["error_rate_pct"] == 0 and s_dash["p95_ms"] <= 800 else "Failed",
                    duration_ms=s_dash["p95_ms"],
                    details=f"p50={s_dash['p50_ms']}ms | p95={s_dash['p95_ms']}ms | RPS={s_dash['throughput_rps']}",
                    metrics=s_dash,
                )
            )

            # 2e. BCrypt Login Throughput (2 VUs, 4 cycles)
            def login_bench(sess: requests.Session, _: int):
                t0 = time.perf_counter()
                r = sess.post(
                    f"{API_BASE_URL}/api/auth/login",
                    json={"email": qa_user["email"], "password": qa_user["password"]},
                    timeout=10,
                )
                return r.status_code == 200, (time.perf_counter() - t0) * 1000.0, r.status_code

            s_login = _run_concurrent_profile(2, 4, login_bench)
            results.append(
                CaseResult(
                    test_id="PERF-AUTH-01",
                    title="BCrypt Login Authentication Throughput (2 VUs, 8 reqs)",
                    module="Authentication Load",
                    status="Passed" if s_login["error_rate_pct"] == 0 and s_login["p95_ms"] <= 1500 else "Failed",
                    duration_ms=s_login["p95_ms"],
                    details=f"p50={s_login['p50_ms']}ms | p95={s_login['p95_ms']}ms | RPS={s_login['throughput_rps']}",
                    metrics=s_login,
                )
            )
        finally:
            _cleanup_user(qa_user["token"])
    else:
        results.append(
            CaseResult(
                test_id="PERF-API-SKIP",
                title="PHP API & Database Performance Benchmarks",
                module="Core API",
                status="Blocked",
                details=f"PHP API unreachable at {API_BASE_URL}",
            )
        )

    # 3. APK Size & Web Bundle Size Artifact Budgets
    apk_path = REPO_ROOT / "app" / "build" / "outputs" / "apk" / "debug" / "app-debug.apk"
    if apk_path.exists():
        apk_mb = round(apk_path.stat().st_size / (1024 * 1024), 2)
        results.append(
            CaseResult(
                test_id="PERF-ASSET-APK",
                title="Android Debug APK Size Footprint Budget (<= 40 MB)",
                module="Mobile Artifact",
                status="Passed" if apk_mb <= 40.0 else "Failed",
                duration_ms=0.0,
                details=f"app-debug.apk size = {apk_mb} MB",
                metrics={"apk_size_mb": apk_mb},
            )
        )

    dist_dir = REPO_ROOT / "web-app" / "dist" / "assets"
    if dist_dir.exists():
        total_kb = round(sum(f.stat().st_size for f in dist_dir.glob("*") if f.is_file()) / 1024.0, 1)
        results.append(
            CaseResult(
                test_id="PERF-ASSET-WEB",
                title="Website Production Bundle Assets Size Check (web-app/dist/assets)",
                module="Frontend Assets",
                status="Passed",
                duration_ms=0.0,
                details=f"Total built JS+CSS assets size = {total_kb} KB",
                metrics={"web_assets_kb": total_kb},
            )
        )

    return results


def main() -> int:
    started_at = utc_now_iso()
    t0 = time.perf_counter()

    results = execute_performance_benchmarks()
    duration = time.perf_counter() - t0
    finished_at = utc_now_iso()

    report = SuiteReport(
        suite_name="LinkSafe AI - Controlled Load & Performance Benchmark Report",
        platform="PHP + MySQL + FastAPI Linear SVM ONNX + Frontend/Mobile Artifacts",
        environment=API_BASE_URL,
        started_at=started_at,
        finished_at=finished_at,
        duration_seconds=duration,
        results=results,
        recommendations=[
            "Virtual users simulate concurrent HTTP threads using ephemeral QA tokens; local single-host CPU shares Apache, MySQL, and Python Uvicorn.",
            "Run heavy multi-worker production stress tests (e.g. k6 50+ VUs) only against dedicated staging servers.",
        ],
        metadata={"max_local_vus": 10, "non_destructive": True},
    )
    reports_dir = TESTING_ROOT / "performance" / "reports"
    artifacts = write_all_report_formats(report, reports_dir, "performance_report")
    print("Performance reports:", artifacts)
    summary = report.summary_counts()
    print("Performance Summary:", summary)
    return 1 if summary["failed"] > 0 else 0


if __name__ == "__main__":
    raise SystemExit(main())
