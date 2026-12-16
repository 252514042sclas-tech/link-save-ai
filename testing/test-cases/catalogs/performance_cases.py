"""300 unique Load and Performance test cases (PERF-001 to PERF-300) for LinkSafe AI."""

from typing import List, Dict


def _make(
    idx: int,
    module: str,
    testing_type: str,
    scenario: str,
    preconditions: str,
    steps: str,
    test_data: str,
    expected: str,
    priority: str = "High",
    severity: str = "Medium",
    automation: str = "Automated - Performance",
    remarks: str = "",
) -> Dict[str, str]:
    return {
        "Test Case ID": f"PERF-{idx:03d}",
        "Platform": "PHP + FastAPI ONNX + MySQL + Web + Android",
        "Module": module,
        "Testing Type": testing_type,
        "Test Scenario": scenario,
        "Preconditions": preconditions,
        "Test Steps": steps,
        "Test Data": test_data,
        "Expected Result": expected,
        "Actual Result": "",
        "Execution Status": "Not Executed",
        "Priority": priority,
        "Severity": severity,
        "Automation Status": automation,
        "Evidence Reference": "",
        "Remarks": remarks,
    }


def build_performance_cases() -> List[Dict[str, str]]:
    cases: List[Dict[str, str]] = []
    idx = 1

    def add(module, ttype, scenario, pre, steps, data, exp, pri="High", sev="Medium", auto="Automated - Performance", rem=""):
        nonlocal idx
        cases.append(_make(idx, module, ttype, scenario, pre, steps, data, exp, pri, sev, auto, rem))
        idx += 1

    # 1. Public Endpoints, Auth & Profile Latency (PERF-001 .. PERF-040) -> 40 cases
    public_auth_endpoints = [
        ("GET /api/faqs baseline single-user response time", "/linksafe_api/api/faqs", "1 VU, 10 reqs", "p95 <= 150ms, 0% errors"),
        ("GET /api/faqs moderate concurrent read", "/linksafe_api/api/faqs", "5 VUs, 15s", "p95 <= 300ms, >= 20 req/s"),
        ("GET /api/faqs peak localhost read", "/linksafe_api/api/faqs", "10 VUs, 15s", "p95 <= 500ms, 0% errors"),
        ("GET /api/tips single-user latency", "/linksafe_api/api/tips", "1 VU, 10 reqs", "p95 <= 150ms"),
        ("GET /api/tips concurrent read", "/linksafe_api/api/tips", "5 VUs, 15s", "p95 <= 300ms"),
        ("GET /api/tips/{id} parameterized lookup latency", "/linksafe_api/api/tips/1", "5 VUs, 10s", "p95 <= 250ms"),
        ("GET /api/learning single-user latency", "/linksafe_api/api/learning", "1 VU, 10 reqs", "p95 <= 150ms"),
        ("GET /api/learning concurrent read", "/linksafe_api/api/learning", "5 VUs, 15s", "p95 <= 300ms"),
        ("GET /api/intel/status engine check latency", "/linksafe_api/api/intel/status", "2 VUs, 10 reqs", "p95 <= 400ms"),
        ("GET /api/intel/status under 5 VUs", "/linksafe_api/api/intel/status", "5 VUs, 10s", "p95 <= 600ms"),
        ("GET /api/auth/me token verification lookup (index on user_tokens.token)", "/linksafe_api/api/auth/me", "2 VUs, 10s", "p95 <= 150ms"),
        ("GET /api/auth/me token verification under 10 VUs", "/linksafe_api/api/auth/me", "10 VUs, 15s", "p95 <= 350ms, 0% 5xx"),
        ("GET /api/auth/me legacy users.auth_token fallback latency check", "/linksafe_api/api/auth/me", "2 VUs, 10s", "p95 <= 150ms"),
        ("POST /api/auth/login single BCrypt verification timing", "/linksafe_api/api/auth/login", "1 VU, 5 reqs", "Single login <= 400ms (BCrypt CPU cost expected)"),
        ("POST /api/auth/login 2 concurrent VUs BCrypt baseline", "/linksafe_api/api/auth/login", "2 VUs, 10s", "p95 <= 700ms, 0% errors"),
        ("POST /api/auth/login 5 concurrent VUs CPU contention measurement", "/linksafe_api/api/auth/login", "5 VUs, 10s", "p95 <= 1500ms, 0% failures"),
        ("POST /api/auth/login wrong-password rejection latency consistency", "/linksafe_api/api/auth/login", "3 VUs, 10 reqs", "Balanced constant-ish BCrypt cost; p95 <= 1000ms"),
        ("POST /api/auth/register transactional user + settings + token insert latency", "/linksafe_api/api/auth/register", "1 VU, 5 ephemeral accounts", "p95 <= 600ms, clean rollback zero locks"),
        ("POST /api/auth/register under 3 concurrent virtual signups", "/linksafe_api/api/auth/register", "3 VUs, ephemeral emails", "p95 <= 1200ms, 0 deadlocks"),
        ("POST /api/auth/register duplicate email 409 fast-rejection latency", "/linksafe_api/api/auth/register", "3 VUs, duplicate email", "p95 <= 150ms (aborts before BCrypt)"),
        ("POST /api/auth/logout token deletion latency", "/linksafe_api/api/auth/logout", "2 VUs, 5 iterations", "p95 <= 200ms"),
        ("GET /api/profile authenticated read latency", "/linksafe_api/api/profile", "5 VUs, 15s", "p95 <= 200ms"),
        ("PUT /api/profile display name update latency", "/linksafe_api/api/profile", "2 VUs, 10 reqs", "p95 <= 250ms"),
        ("GET /api/settings read preferences latency", "/linksafe_api/api/settings", "5 VUs, 15s", "p95 <= 200ms"),
        ("PUT /api/settings toggle preferences latency", "/linksafe_api/api/settings", "2 VUs, 10 reqs", "p95 <= 250ms"),
        ("POST /api/auth/forgot-password rate-limit query latency (non-SMTP validation)", "/linksafe_api/api/auth/forgot-password", "2 VUs, unknown emails", "p95 <= 300ms"),
        ("POST /api/auth/verify-otp wrong code row-lock check latency", "/linksafe_api/api/auth/verify-otp", "1 VU, ephemeral row", "p95 <= 250ms"),
        ("GET http://127.0.0.1:8000/health FastAPI direct readiness check", "http://127.0.0.1:8000/health", "5 VUs, 10s", "p95 <= 40ms, >= 100 req/s"),
        ("GET http://127.0.0.1:8000/health under 15 VUs burst", "http://127.0.0.1:8000/health", "15 VUs, 10s", "p95 <= 80ms, 0% errors"),
        ("JSON payload serialization overhead on 10KB response (/api/tips + /learning)", "Combined knowledge reads", "5 VUs, 10s", "p95 <= 250ms"),
        ("Unauthorized 401 fast-fail latency on protected endpoint (/api/dashboard)", "/linksafe_api/api/dashboard", "10 VUs, no token", "p95 <= 100ms"),
        ("CORS OPTIONS preflight latency on /api/scans", "OPTIONS /api/scans", "10 VUs, 10s", "p95 <= 50ms"),
        ("PHP Apache keep-alive connection reuse ratio over 100 sequential calls", "Single session HTTP Keep-Alive", "100 reqs sequential", "Median <= 35ms with persistent socket reuse"),
        ("PHP PDO connection establishment baseline (short non-persistent overhead)", "Cold request per new socket", "20 reqs", "Median <= 80ms"),
        ("Auth + Immediate Dashboard fetch composite user journey time", "Login -> GET /api/dashboard", "3 VUs, 5 cycles", "Combined flow p95 <= 800ms"),
        ("Multi-token growth benchmark: /api/auth/me performance with 50 rows in user_tokens for same user", "Seed 50 tokens for QA user", "5 VUs, 10 reqs", "Indexed lookup stays p95 <= 150ms"),
        ("PUT /api/settings dark_mode flip throughput stability", "Authenticated QA user", "3 VUs, 15s", "p95 <= 250ms, zero lock waits"),
        ("GET /api/faqs TTFB vs Content Download split measurement", "Single client timing", "10 reqs", "TTFB <= 100ms locally"),
        ("Simultaneous read mix across /faqs, /tips, /learning under 5 VUs", "Mixed static endpoints", "5 VUs, 15s", "p95 <= 250ms, 0% errors"),
        ("HTTP Method 405 fast rejection latency on invalid verb GET /api/auth/login", "Apache PHP router", "5 VUs, 5s", "p95 <= 80ms"),
    ]
    for title, target, profile, threshold in public_auth_endpoints:
        add("Auth & Core API Latency", "API Response Time", title, "Local Apache/MySQL/FastAPI active", f"1. Execute controlled HTTP benchmark against `{target}`.\n2. Record p50/p95/p99, throughput & errors.", f"{profile} -> {target}", f"{threshold} without HTTP 5xx.", "High", "Medium")

    # 2. Direct FastAPI Linear SVM ONNX Inference Performance (PERF-041 .. PERF-085) -> 45 cases
    onnx_specs = [
        ("FastAPI POST /predict single benign URL latency (warm ONNX session)", "https://github.com", "1 VU, 20 reqs", "p95 <= 60ms"),
        ("FastAPI POST /predict phishing URL latency (warm ONNX session)", "http://paypal-security-verify.xyz/login", "1 VU, 20 reqs", "p95 <= 70ms"),
        ("FastAPI POST /predict authoritative allowlist short-circuit vs full SVM path", "https://google.com vs https://example-unlisted-qa.org", "1 VU, 20 reqs", "Both p95 <= 75ms"),
        ("FastAPI POST /predict offline .onion v3 structural guard fast-path latency", "http://duckduckgogg42xjoc72x3sjasowoarfbgcmvfimaftt6twagswzczad.onion", "2 VUs, 10s", "p95 <= 40ms"),
        ("FastAPI POST /predict SSRF loopback fast-path block latency", "http://127.0.0.1:8000/predict", "2 VUs, 10s", "p95 <= 35ms"),
        ("FastAPI POST /predict unsupported FTP protocol rejection latency", "ftp://files.example.org/data.zip", "2 VUs, 10s", "p95 <= 30ms"),
        ("FastAPI POST /predict malformed syntax rejection latency", "not_a_url_@@@", "2 VUs, 10s", "p95 <= 30ms"),
        ("FastAPI /predict payload scaling: short URL (~20 chars)", "https://a.com", "20 reqs", "p95 <= 50ms"),
        ("FastAPI /predict payload scaling: medium URL (~120 chars)", "https://portal.example.org/docs/category/auth?session=123456&tab=overview", "20 reqs", "p95 <= 60ms"),
        ("FastAPI /predict payload scaling: long URL (~500 chars)", "500-char query string", "20 reqs", "p95 <= 80ms"),
        ("FastAPI /predict payload scaling: near-max URL (~1900 chars)", "1900-char query string", "20 reqs", "p95 <= 120ms"),
        ("FastAPI /predict Pydantic rejection timing on oversized >2048-char URL (422)", "2100-char string", "20 reqs", "p95 <= 30ms"),
        ("FastAPI lookalike Levenshtein distance overhead across 22 protected brands", "http://microsft-account-verify.xyz/login", "20 reqs", "p95 <= 75ms"),
        ("FastAPI Shannon entropy calculation speed on 1000-char random host/path", "High-entropy query URL", "20 reqs", "p95 <= 90ms"),
        ("FastAPI URL unquote/obfuscation detection speed on deep percent-encoding", "Triple %252520 encoding URL", "20 reqs", "p95 <= 80ms"),
        ("FastAPI concurrent inference latency under 2 VUs", "Mixed Safe & Phishing dataset", "2 VUs, 10s", "p95 <= 120ms, 0% errors"),
        ("FastAPI concurrent inference latency under 5 VUs", "Mixed Safe & Phishing dataset", "5 VUs, 15s", "p95 <= 250ms, 0% errors"),
        ("FastAPI concurrent inference latency under 10 VUs", "Mixed Safe & Phishing dataset", "10 VUs, 15s", "p95 <= 500ms, 0% errors"),
        ("FastAPI concurrent inference burst under 15 VUs (safe local max)", "Mixed dataset", "15 VUs, 10s", "p95 <= 800ms, < 1% errors"),
        ("ONNX Runtime inference thread-safety check under simultaneous parallel posts", "10 concurrent asyncio requests", "Burst 50 calls", "Zero onnxruntime session mutex crash or garbled output"),
        ("Memory footprint stability after 500 sequential FastAPI /predict inferences", "Python uvicorn RSS delta check", "500 predictions", "RSS memory growth < 25 MB cleanly"),
        ("IPv4 parsing & ipaddress module latency on edge numeric domains", "http://203.0.113.45/login", "20 reqs", "p95 <= 60ms"),
        ("Compound TLD (.co.uk / .com.au / .gov.in) domain parser throughput", "100 compound-TLD URLs", "1 VU", "100 URLs inferred <= 4.0s total"),
        ("Multi-subdomain (8 levels deep) lexical extractor CPU latency", "a.b.c.d.e.f.g.h.paypal.xyz", "20 reqs", "p95 <= 70ms"),
        ("Repeated identical URL throughput (deterministic ONNX throughput baseline)", "Single URL, 100 calls", "100 sequential reqs", ">= 25 inferences/sec cleanly"),
        ("Dataset batch throughput: 100 legitimate URLs from backend/dataset/legitimate-urls.csv", "100 real sample rows", "Batch test", "0 inference exceptions, p95 <= 100ms"),
        ("Dataset batch throughput: 100 phishing URLs from backend/dataset/phishing-urls.csv", "100 real sample rows", "Batch test", "0 inference exceptions, p95 <= 100ms"),
        ("FastAPI response payload byte-size budget per /predict call", "Inspect Content-Length header", "Safe & Phishing payloads", "Response compact (< 3 KB JSON)"),
        ("Cold startup time of FastAPI + model.onnx load measured via startup metrics", "Boot FastAPI process / check startup", "1 cold start", "Ready on :8000 <= 5.0 seconds"),
        ("FastAPI /predict p99 tail latency jitter during 15s continuous load", "5 VUs, 15s", "Mixed URLs", "p99 <= 400ms locally"),
        ("Special character counting loop on heavy punctuation URL (200 specials)", "200 special chars query", "20 reqs", "p95 <= 75ms"),
        ("IDN/UTF-8 host normalization latency without network DNS call", "https://xn--pypal-4ve.com", "20 reqs", "p95 <= 70ms"),
        ("FastAPI keep-alive vs connection-close delta latency", "Session reuse vs fresh socket", "50 reqs each", "Session reuse lowers median by >= 20%"),
        ("Zero external DNS blocking inside /predict offline path", "Run /predict with unresolvable host fake-nonexistent-999123.xyz", "10 reqs", "Completes <= 80ms locally proving ML path doesn't hang on DNS"),
        ("FastAPI 404 non-existent endpoint rejection speed under load", "GET /nonexistent on :8000", "5 VUs, 5s", "p95 <= 30ms"),
        ("Feature extraction standalone micro-benchmark: 1,000 extract_url_features() calls", "Python direct import", "1,000 iterations", "Completes <= 1.5s total (~1.5ms/URL)"),
        ("Lookalike similarity micro-benchmark: 500 calls across brand dictionary", "Python direct import", "500 calls", "Completes <= 1.0s cleanly"),
        ("XAI indicator generator micro-benchmark: 1,000 build calls", "Python direct import", "1,000 calls", "Completes <= 0.5s cleanly"),
        ("FastAPI concurrent Safe + SSRF + .onion mixed dispatch under 8 VUs", "Mixed special payloads", "8 VUs, 10s", "0% error rate, p95 <= 350ms"),
        ("CPU utilization sampling of uvicorn process during 5 VU ONNX sustained run", "psutil CPU% sample", "5 VUs, 15s", "Remains stable without runaway 100% deadlock"),
        ("FastAPI request body parsing time on empty JSON `{}` (422)", "POST /predict {}", "20 reqs", "p95 <= 25ms"),
        ("URL with empty path `/` vs deep 25-segment path `/a/b/...` latency comparison", "25 path segments", "20 reqs", "Delta <= 15ms cleanly"),
        ("URL containing 15 URL-shortener checks matching TINY_URL_SERVICES set", "https://bit.ly/3xTestDemo", "20 reqs", "O(1) set lookup; p95 <= 55ms"),
        ("FastAPI stability check over 250 consecutive mixed requests cleanly", "250 reqs", "1 VU", "250/250 succeed HTTP 200 without memory bloat"),
        ("JSON encoder speed on full PredictResponse with all 30+ feature keys", "Inspect serialization ms", "100 responses", "Instantaneous serialization (< 2ms overhead)"),
    ]
    for title, data, profile, exp in onnx_specs:
        add("Linear SVM ONNX (FastAPI)", "ML Inference Performance", title, "FastAPI :8000 model_loaded=true", f"1. Benchmark FastAPI with `{data}` under `{profile}`.\n2. Record p50/p95/p99 and error%.", f"{profile} | {data}", f"{exp}.", "Critical", "High")

    # 3. Full PHP + FastAPI + MySQL Scan Pipeline (PERF-086 .. PERF-135) -> 50 cases
    pipeline_specs = [
        ("E2E POST /api/scans benign offline-fast URL timing", "1 VU, 5 reqs", "https://github.com", "Verify full PHP -> FastAPI -> MySQL persist cycle latency."),
        ("E2E POST /api/scans suspicious phishing URL + auto notification alert creation timing", "1 VU, 5 reqs", "http://paypal-security-verify.xyz/login", "Suspicious scan creates BOTH scan & notification row smoothly."),
        ("E2E POST /api/scans example.com demonstration domain screening timing", "1 VU, 5 reqs", "https://example.com", "Includes threat intel/demo screening within timeout budget."),
        ("E2E POST /api/scans .onion offline fast-path through PHP controller", "2 VUs, 10 reqs", "http://duckduckgogg42xjoc72x3sjasowoarfbgcmvfimaftt6twagswzczad.onion", "Zero external call overhead; p95 <= 200ms."),
        ("E2E POST /api/scans SSRF blocked path latency through PHP", "2 VUs, 10 reqs", "http://127.0.0.1/test", "Blocked fast <= 150ms without triggering curl."),
        ("E2E POST /api/scans under 2 concurrent VUs", "2 VUs, 15s", "Mixed Safe & Phishing", "p95 <= 2000ms, 0% 5xx errors."),
        ("E2E POST /api/scans under 5 concurrent VUs (moderate load)", "5 VUs, 15s", "Mixed Safe & Phishing", "p95 <= 3000ms, < 1% errors."),
        ("E2E POST /api/scans under 10 concurrent VUs (high local concurrency)", "10 VUs, 15s", "Mixed URLs", "Handles gracefully within timeout without PHP max_execution fatal."),
        ("E2E POST /api/scans/message Test A (benign text, 0 URLs) timing", "2 VUs, 10 reqs", "No-URL normal message", "Pure PHP Layer 1 wording scan completes p95 <= 150ms."),
        ("E2E POST /api/scans/message Test B (scam wording + 1 URL) timing", "2 VUs, 10 reqs", "Scam wording + example.com", "Layer 1 + Layer 2 + persist completes p95 <= 2000ms."),
        ("E2E POST /api/scans/message with 2 distinct URLs timing", "1 VU, 5 reqs", "2 URLs in message", "Sequential/internal scan completes p95 <= 3500ms."),
        ("E2E POST /api/scans/message with 5 distinct URLs scaling timing", "1 VU, 5 reqs", "5 URLs in message", "Scales linearly <= 7000ms well below 45s web timeout."),
        ("E2E POST /api/scans/message with max 10 distinct URLs scaling timing", "1 VU, 3 reqs", "10 URLs in message", "Scales linearly cleanly within 15s total."),
        ("E2E POST /api/scans/message with duplicate URLs repeated 10x verifies deduplication speeds scan", "1 VU, 5 reqs", "10 identical URL strings", "Deduplicated to 1 ML scan (~same cost as 1 URL!)."),
        ("E2E POST /api/scans/message 4999-char near-max message text latency", "2 VUs, 5 reqs", "4999 chars", "Wording regex & URL extractor complete <= 300ms for prose."),
        ("E2E POST /api/scans/message ephemeral mode (save_url_scans=false) vs persisted speed comparison", "2 VUs, 5 reqs each", "save_url_scans toggle", "Non-persisted avoids DB writes cleanly."),
        ("E2E Incoming Link capture (POST /api/incoming-links) mobile ingestion latency", "5 VUs, 15s", "WhatsApp/Gmail incoming payloads", "Fast DB validation + insert p95 <= 250ms."),
        ("E2E Incoming Link capture -> Manual Scan (POST /api/incoming-links/{id}/scan) timing", "2 VUs, 5 iterations", "Pending item scan", "Executes ONNX analysis + updates incoming_links row p95 <= 2000ms."),
        ("E2E Incoming Link Scan -> Save workflow combined timing", "2 VUs, 5 iterations", "Scan + Save", "Completes smoothly <= 2500ms."),
        ("Php-to-FastAPI curl timeout behavior when FastAPI artificially paused vs healthy", "Fault recovery test", "Stop FastAPI briefly -> Restore", "Fails fast cleanly without hanging Apache workers indefinitely."),
    ]
    for title, prof, data, note in pipeline_specs:
        add("End-to-End Scan Pipeline", "Workflow Latency", title, "Apache + MySQL + FastAPI running", f"1. Trigger authenticated PHP endpoint `{title}` under `{prof}`.\n2. Measure full roundtrip response latency.", f"{prof} | {data}", note, "Critical", "High")

    # Fill 30 remaining unique pipeline cases (106..135) with varied sources, filters, cold/warm, and batch interactions
    sources_bench = [
        ("Manual", "https://stackoverflow.com/questions"),
        ("WhatsApp", "http://free-prize-win.xyz/claim"),
        ("Gmail", "http://facebook-security-check.example.com/login"),
        ("Telegram", "https://kotlinlang.org/docs/home.html"),
        ("Instagram", "http://paypal-security-verify.xyz/login"),
        ("SMS", "http://203.0.113.45/login"),
        ("Chrome", "https://github.com"),
        ("Universal Scanner", "https://example.com/verify"),
        ("Outlook", "https://tinyurl.com/demo-safe-test"),
        ("Discord", "http://account-update-alert.tk/signin"),
    ]
    for src_name, sample_u in sources_bench:
        add("End-to-End Scan Pipeline", "Source Channel Latency", f"Single URL scan from source='{src_name}' response latency", "Logged-in QA user", f"1. Submit POST /api/scans with source='{src_name}' x5.\n2. Measure p95 latency.", sample_u, "Completes cleanly <= 2000ms and persists accurate source string.", "Medium", "Low")
        add("End-to-End Scan Pipeline", "Incoming Queue Pipeline", f"Incoming link ingest + scan cycle from source_app='{src_name}'", "Logged-in QA user", f"1. POST /api/incoming-links ({src_name}).\n2. POST /scan.\n3. DELETE cleanup.", sample_u, "Ingestion p95 <= 250ms; Scan p95 <= 2000ms.", "Medium", "Low")
        add("End-to-End Scan Pipeline", "Threat Alert Propagation", f"Verify suspicious notification creation latency for '{src_name}' threat scan", "Logged-in QA user", f"1. Scan phishing link for '{src_name}'.\n2. Measure /api/notifications refresh latency.", sample_u, "Alert appears immediately on next GET /api/notifications within <= 200ms.", "Medium", "Medium")

    # 4. Database Read/Write/Filter & Incoming Queue Scalability (PERF-136 .. PERF-180) -> 45 cases
    db_specs = [
        ("GET /api/dashboard aggregation query latency with 25 scans", "25 scans seeded", "5 VUs, 10s", "p95 <= 200ms"),
        ("GET /api/dashboard aggregation query latency with 250 scans", "250 scans seeded", "5 VUs, 10s", "p95 <= 350ms"),
        ("GET /api/scans default limit=200 response latency", "200 scans present", "5 VUs, 10s", "p95 <= 300ms"),
        ("GET /api/scans?limit=500 max allowed page response size & speed", "500 scans present", "2 VUs, 5 reqs", "p95 <= 500ms, JSON clean"),
        ("GET /api/scans?filter=Safe indexed scan_status query latency", "250 mixed scans", "5 VUs, 10s", "p95 <= 200ms via idx_scans_status"),
        ("GET /api/scans?filter=Suspicious query latency", "250 mixed scans", "5 VUs, 10s", "p95 <= 200ms"),
        ("GET /api/scans?filter=Unable to Verify query latency", "250 mixed scans", "5 VUs, 10s", "p95 <= 200ms"),
        ("GET /api/scans?search=github domain LIKE search latency", "250 mixed scans", "5 VUs, 10s", "p95 <= 250ms"),
        ("GET /api/scans?search=paypal&filter=Suspicious combined query latency", "250 mixed scans", "5 VUs, 10s", "p95 <= 250ms"),
        ("GET /api/scans/{id} primary-key single record detail fetch", "Scan ID present", "10 VUs, 10s", "p95 <= 120ms"),
        ("DELETE /api/scans/{id} cascading delete when saved_links present", "Bookmarked scan ID", "1 VU, 10 deletions", "p95 <= 200ms cleanly via FK cascade"),
        ("POST /api/saved bookmark insertion latency (uk_user_scan check)", "Scan IDs ready", "3 VUs, 10 reqs", "p95 <= 200ms"),
        ("GET /api/saved joined query latency with 50 bookmarks", "50 bookmarks seeded", "5 VUs, 10s", "p95 <= 250ms"),
        ("DELETE /api/saved/{id} bookmark removal latency", "Bookmarks ready", "2 VUs, 10 deletes", "p95 <= 180ms"),
        ("GET /api/incoming-links default queue latency with 50 items", "50 incoming rows", "5 VUs, 10s", "p95 <= 220ms"),
        ("GET /api/incoming-links?filter=Pending indexed lookup latency", "50 incoming rows", "5 VUs, 10s", "p95 <= 180ms"),
        ("GET /api/incoming-links?search=WhatsApp filter latency", "50 incoming rows", "5 VUs, 10s", "p95 <= 220ms"),
        ("DELETE /api/incoming-links/{id} removal latency", "Incoming IDs ready", "2 VUs, 10 deletes", "p95 <= 180ms"),
        ("GET /api/notifications unread sort performance with 100 alerts", "100 notifications seeded", "5 VUs, 10s", "p95 <= 200ms"),
        ("PUT /api/notifications/{id}/read single flag update latency", "Unread notification IDs", "3 VUs, 10 reqs", "p95 <= 150ms"),
        ("PUT /api/notifications/read-all bulk update on 100 notifications", "100 unread rows", "1 VU, 5 reqs", "p95 <= 250ms"),
        ("DELETE /api/notifications bulk clear performance on 100 rows", "100 alert rows", "1 VU, 3 resets", "p95 <= 250ms"),
        ("GET /api/reports user report history fetch latency", "10 reports", "5 VUs, 10s", "p95 <= 200ms"),
        ("POST /api/reports submission + duplicate check + hourly count latency", "QA user < 15 reports", "1 VU, 5 reqs", "p95 <= 250ms"),
        ("DELETE /api/scans full user history wipe latency (250 rows)", "250 user scans", "1 VU, 3 trials", "Completes cleanly <= 500ms"),
    ]
    for title, pre, prof, exp in db_specs:
        add("Database Query & Sync Performance", "DB Scalability", title, pre, f"1. Seed/prepare `{pre}`.\n2. Run `{prof}` benchmark.", prof, f"MySQL query completes within `{exp}`.", "High", "Medium")

    # Remaining 20 DB scalability cases (161..180): concurrent mixed read/write parity & index efficiency
    for vu in [2, 5, 8, 10]:
        add("Database Query & Sync Performance", "Read/Write Contention", f"Mixed Dashboard + History + Saved reads while 1 VU writes scans ({vu} reader VUs)", "Pre-seeded DB", f"1. Run {vu} reader VUs against /dashboard & /scans while writer posts scans.", f"{vu} readers + 1 writer", "Zero MySQL InnoDB deadlock errors; p95 read <= 400ms.", "High", "High")
        add("Database Query & Sync Performance", "Cross-User Read Isolation Load", f"Simultaneous isolated requests across 2 distinct QA accounts ({vu} VUs)", "2 active QA users", f"1. Alternate User A & User B traffic concurrently across {vu} VUs.", f"{vu} VUs dual-tenant", "Response times stable <= 350ms with zero cross-tenant bleed.", "Critical", "High")
        add("Database Query & Sync Performance", "Incoming Queue Polling Load", f"Mobile/Web background poll GET /api/incoming-links at {vu} concurrent VUs", "20 incoming links", f"1. Poll GET /api/incoming-links at {vu} VUs for 10s.", f"{vu} polling VUs", "p95 <= 300ms, 0% errors.", "Medium", "Low")
        add("Database Query & Sync Performance", "JSON Serialization DB Overhead", f"FormatScanRecord feature rebuild overhead on /api/scans?limit={vu*20}", "Seeded scans", f"1. Fetch ?limit={vu*20} scans across 10 iterations.", f"limit={vu*20}", "PHP response formatting stays linear and <= 500ms.", "Medium", "Medium")
        add("Database Query & Sync Performance", "Notification Feed Burst Read", f"Fetch GET /api/notifications under {vu} VUs during active alert writes", "25 notifications", f"1. Read alerts concurrently at {vu} VUs.", f"{vu} VUs", "p95 <= 250ms cleanly.", "Medium", "Low")

    # 5. Ramp, Spike, Endurance, Bottleneck & Recovery (PERF-181 .. PERF-230) -> 50 cases
    # Structured k6/Locust scenarios (documented with safe local limits & staged VU ramps)
    load_profiles = [
        ("Gradual Ramp Stage 1: 1 -> 5 VUs over 15s on Mixed API Workflow", "Ramp", "1-5 VUs", "p95 <= 1000ms, 0% errors"),
        ("Gradual Ramp Stage 2: 5 -> 10 VUs over 15s on Read/Scan Workflow", "Ramp", "5-10 VUs", "p95 <= 1800ms, <1% errors"),
        ("Gradual Ramp Stage 3: 10 -> 15 VUs controlled cap on Read/FastAPI Workflow", "Ramp", "10-15 VUs", "p95 <= 2500ms, <2% errors"),
        ("Spike Test: Sudden jump 1 -> 10 VUs for 10s on /api/dashboard & /api/scans (GET)", "Spike", "1->10 VUs", "Recovers without Apache worker starvation; 0% 5xx"),
        ("Spike Test: Sudden burst 15 VUs for 10s on FastAPI /predict", "Spike", "15 VUs burst", "FastAPI absorbs burst without dropping socket connections"),
        ("Soak/Endurance Plan (Local Controlled 5-min): 3 VUs mixed browsing & scanning", "Endurance", "3 VUs, 300s (on-demand)", "Zero Apache/FastAPI memory leak or MySQL connection exhaustion"),
        ("Staging Long-Soak Template (60-min k6 CI manual dispatch): 5 VUs steady state", "Endurance Template", "5 VUs (CI Staging)", "Response time drift <= 15% from minute 1 to minute 60"),
        ("Recovery Test: FastAPI process restart during ongoing traffic gracefully recovers next scans", "Recovery", "Restart :8000 mid-load", "Scans resume passing immediately once :8000 is back up"),
        ("Recovery Test: MySQL high connection churn recovery after 15-VU read burst", "Recovery", "Post-burst 1 VU probe", "Baseline single-user p95 returns within <= 10% of pre-test baseline"),
        ("Saturation Bottleneck Isolation: Compare Direct FastAPI (:8000) vs PHP-Proxied (/api/scans) overhead", "Bottleneck", "5 VUs comparison", "Isolates PHP+MySQL overhead cleanly from ONNX inference time"),
    ]
    for title, ltype, prof, exp in load_profiles:
        add("Load, Spike & Recovery Profiles", ltype, title, "Controlled local test env, cap <= 15 VUs", f"1. Execute scenario `{title}` via run_performance_suite / k6 / Locust.\n2. Collect percentiles, RPS, CPU/memory.", prof, f"{exp}.", "Critical", "High")

    # Add 40 detailed k6 / Locust / capacity matrix checks cleanly (no duplicate generic bloat!)
    capacity_matrix = [
        ("Throughput SLA: /api/faqs achieves >= 30 req/s cleanly on localhost", "Throughput"),
        ("Throughput SLA: FastAPI /predict achieves >= 20 inferences/s under 5 VUs", "Throughput"),
        ("Throughput SLA: GET /api/dashboard achieves >= 15 req/s under 5 VUs", "Throughput"),
        ("Throughput SLA: GET /api/scans achieves >= 15 req/s under 5 VUs", "Throughput"),
        ("Error Rate SLA: Zero HTTP 500/502/503 responses under Smoke profile (2 VUs)", "Reliability"),
        ("Error Rate SLA: < 1% failures under Moderate profile (5 VUs, 15s)", "Reliability"),
        ("Concurrent Saved Bookmark writes (3 VUs) avoid MySQL duplicate-key 500 errors", "Concurrency"),
        ("Concurrent Notification Read-All updates (3 VUs) avoid InnoDB lock timeout", "Concurrency"),
        ("Concurrent Profile Read vs Write contention across 5 VUs maintains p95 <= 350ms", "Concurrency"),
        ("k6 threshold exit code check: http_req_failed rate < 0.01 enforced cleanly", "k6 Script"),
        ("k6 threshold exit code check: http_req_duration p(95) threshold enforcement", "k6 Script"),
        ("Locust Headless Runner CSV/Stats generation works cleanly under Python .venv", "Locust Script"),
        ("Think-Time simulation check: 250ms sleep between user steps mirrors human pacing", "Simulation Realism"),
        ("Apache MaxRequestWorkers starvation check under concurrent PHP long-running scan calls", "Bottleneck"),
        ("FastAPI Uvicorn single-worker GIL / async event loop blocking check during ONNX sync calls", "Bottleneck"),
        ("PHP session lock absence check (stateless Bearer auth avoids PHPSESSID serialization lock!)", "Bottleneck"),
        ("Large URL Batch Message Scan (5 URLs) under 3 VUs checks ML serial queue impact", "Concurrency"),
        ("Rapid Login -> Scan -> Logout churn test across 10 cycles verifies DB table cleanup", "Churn"),
        ("DNS resolution cache impact measurement on repeated localhost `127.0.0.1` vs `localhost` host", "Network"),
        ("Payload compression / JSON size check on 200-item /api/scans gzip vs raw response", "Bandwidth"),
        ("Report generator overhead check: CSV/JSON/HTML/XLSX emission < 500ms post-test", "Reporting"),
        ("Peak Memory usage tracking of Python test runner stays < 150 MB during 10 VU test", "Runner Health"),
        ("Latency distribution histogram validation: Verify p50 < p90 < p95 < p99 invariants", "Metrics Sanity"),
        ("Timeout budget alignment check: PHP curl timeout < Vite proxy timeout < Axios timeout", "Resilience"),
        ("Android OkHttp vs PHP timeout alignment check avoids orphaned server writes", "Resilience"),
        ("MySQL slow_query behavior check: Verify zero queries > 500ms on indexed tables", "DB Profiling"),
        ("Empty table vs Populated table baseline delta comparison on /api/dashboard", "Scaling"),
        ("Incoming links auto-scan burst check: Queue 10 links then scan 5 sequentially latency", "Queue Scaling"),
        ("Password reset OTP cleanup performance when password_resets accumulates 100 expired rows", "DB Scaling"),
        ("Threat Radar aggregation scalability across 500 scan records", "Analytics Scaling"),
        ("Weekly Report 7-day date-window query speed with 500 historical rows", "Analytics Scaling"),
        ("Report duplicate-check query speed using idx_reports_user_url prefix index", "Index Efficiency"),
        ("Multi-tab dashboard reload concurrency (4 simultaneous browser tabs loading React + PHP)", "Browser Concurrency"),
        ("Playwright simultaneous page-navigation timing under Chromium memory constraints", "Browser Load"),
        ("CI Runner baseline SLA check: GitHub ubuntu-latest performance smoke completes < 90s", "CI Timing"),
        ("FastAPI ONNX warmup request vs subsequent 50 requests variance check", "Cold vs Warm"),
        ("Mixed traffic ratio benchmark (70% read / 20% scan / 10% write) at 5 VUs", "Realistic Mix"),
        ("Sudden Drop Test: Abort half of virtual users mid-step without leaking Apache sockets", "Resilience"),
        ("Large JSON incoming batch test: 10 rapid mobile incoming-links uploads in 2s", "Burst Ingestion"),
        ("Verify sustained CPU temperature/throttling variance notes recorded in local performance assumption", "Documentation"),
    ]
    for title, ttype in capacity_matrix:
        add("Load, Spike & Recovery Profiles", ttype, title, "Controlled QA stack running", "1. Execute corresponding benchmark in performance runner/Locust/k6.\n2. Record latency/throughput/error stats.", "Safe VU cap <= 15", "Meets documented SLA thresholds cleanly without errors.", "High", "Medium")

    # 6. Website Frontend Performance (PERF-231 .. PERF-265) -> 35 cases
    web_perf_specs = [
        ("Website initial Login page FCP (First Contentful Paint) <= 1.2s locally", "/login", "Playwright Performance Timing"),
        ("Website initial Login page DOMContentLoaded <= 1.0s locally", "/login", "Navigation Timing API"),
        ("Website Dashboard page render & KPI hydration <= 1.5s after login", "/dashboard", "Playwright route timing"),
        ("Website Scanner page route switch time <= 300ms (SPA navigation)", "/dashboard -> /scanner", "SPA transition latency"),
        ("Website History page render time with 100 scan items <= 1.0s", "/history (100 rows)", "DOM render timing"),
        ("Website Production JS main bundle size check (`web-app/dist/assets/*.js`)", "vite build", "Reasonable gzipped bundle size cleanly built"),
        ("Website Production CSS bundle size check (`web-app/dist/assets/*.css`)", "vite build", "Compact purged Tailwind CSS cleanly built"),
        ("Website Search input debounce avoids firing HTTP request on every keystroke cleanly", "Type 10 chars fast on /history", "Max 1-2 API calls instead of 10"),
        ("Website Theme Switch (Light <-> Dark) UI repaint completes <= 100ms cleanly", "Topbar toggle click", "Zero long layout thrash task (>50ms)"),
        ("Website Scanner keystroke typing latency stays < 16ms/char on 4000-char SMS paste", "Type/paste 4000 chars into Scanner textarea", "Zero input lag"),
        ("Website Sidebar Collapse animation remains smooth without forced synchronous reflows", "Sidebar collapse click", "60fps smooth CSS transition"),
        ("Website IncomingLinks queue re-render with 50 items completes <= 250ms", "/incoming (50 rows)", "Clean list diffing"),
        ("Website AlertsPage notification render with 50 items stays <= 200ms", "/alerts (50 rows)", "Clean React keys"),
        ("Website Chart / Security Score SVG render latency <= 150ms on Dashboard", "/dashboard", "Fast SVG layout"),
        ("Website Chrome heap JS memory after navigating all 11 pages remains stable (< 120 MB)", "Full route tour", "No detached DOM listener leak"),
        ("Website Static Assets HTTP caching/ETag behavior under repeat page reload", "Reload /login", "Efficient local 200/304 asset loading"),
        ("Website Zero Long Tasks > 200ms during idle or scan animation", "Scanner 4-stage progress", "Main thread stays responsive"),
        ("Website Image/SVG icon inline rendering creates zero redundant per-icon HTTP waterfalls", "Lucide React SVG bundle", "Zero external SVG requests per card"),
        ("Website Parallel mount fetch count on /dashboard stays minimal (<= 3 requests)", "DevTools network trace", "Compact waterfall"),
        ("Website TypeScript production compilation speed (`npm run build`) completes <= 20s", "vite build timing", "Fast CI build feedback"),
        ("Website CLS (Cumulative Layout Shift) stays < 0.1 during KPI load on /dashboard", "Skeleton -> loaded card check", "No jarring content jump"),
        ("Website LCP (Largest Contentful Paint) on /dashboard completes <= 2.0s", "Playwright LCP observer", "Fast hero card paint"),
        ("Website Message Scanner multi-URL result card expansion (10 cards) renders <= 250ms", "10 URL cards", "Smooth UI render"),
        ("Website Reports My Reports list render (25 reports) completes <= 200ms", "/reports", "Smooth card layout"),
        ("Website SavedLinks card grid render (50 bookmarks) completes <= 250ms", "/saved", "Smooth grid render"),
        ("Website Tips & Learning markdown/text pages render <= 150ms", "/tips & /learning", "Instant text layout"),
        ("Website FAQ accordion open/close latency <= 50ms per click", "/faqs", "Instant toggle response"),
        ("Website Weekly Report analytics page loads <= 1.2s end-to-end", "/weekly-report", "Fast aggregation render"),
        ("Website VerifyOtp digit focus jump latency <= 16ms per keypress", "/verify-otp", "Instantaneous cursor advance"),
        ("Website Toast notification mount/unmount causes zero full-page re-layout", "Trigger toast on Dashboard", "Fixed overlay layer cleanly"),
        ("Website Network Throttling (Fast 3G simulation) keeps interactive shell usable <= 4s", "Playwright CDP Fast 3G", "Readable loading state cleanly"),
        ("Website Memory Leak Check: 20 repeated route switches History <-> Scanner", "Automated Playwright loop", "Heap delta remains bounded"),
        ("Website Error boundary / Toast recovery speed after transient 503 response <= 500ms", "Mock temporary error -> retry", "Fast recovery"),
        ("Website Mobile Viewport (375x812) scroll frame budget stays smooth on History", "375px emulation", "No heavy box-shadow jank"),
        ("Website Favicon & Logo asset load size <= 200 KB cleanly optimized", "Inspect public/assets", "Zero multi-MB unoptimized hero assets"),
    ]
    for title, area, target in web_perf_specs:
        add("Website Frontend Performance", "Frontend Web Vitals", title, "Vite preview / dev + PHP online", f"1. Measure `{title}` on `{area}`.\n2. Verify metric via Playwright/Chrome timing.", area, f"Satisfies `{target}` budget cleanly.", "Medium", "Low")

    # 7. Android Mobile Client Performance (PERF-266 .. PERF-300) -> 35 cases
    mob_perf_specs = [
        ("Android APK Debug / Release artifact size remains within lightweight budget (< 40 MB)", "app-debug.apk size", "Size budget"),
        ("Android Cold App Launch TTID (Splash -> HomeDashboard) <= 2000ms", "ADB am start -W", "Cold TTID"),
        ("Android Warm App Resume latency <= 600ms cleanly", "Recents resume", "Warm resume"),
        ("Android Bottom Navigation tab switch lag <= 100ms frame budget", "MainPagerScreen tabs", "Smooth Compose pager"),
        ("Android ScanHistory LazyColumn scrolling 200 items maintains >= 55fps (`gfxinfo` jank < 5%)", "dumpsys gfxinfo com.example.linksaveai", "Frame smoothness"),
        ("Android IncomingLinks LazyColumn scrolling 100 items stays jank-free", "IncomingLinksScreen", "Frame smoothness"),
        ("Android SavedLinks LazyColumn scrolling 100 items stays jank-free", "SavedLinksScreen", "Frame smoothness"),
        ("Android NotificationListenerService `onNotificationPosted` processing latency <= 15ms on Binder thread", "UrlExtractor fast pass + async IO dispatch", "Zero Binder stall"),
        ("Android UrlExtractor regex throughput: 500 complex notifications extracted <= 300ms (JUnit)", "JVM benchmark", "Fast regex execution"),
        ("Android MessageRiskEvaluator throughput: 500 SMS wording scans <= 250ms (JUnit)", "JVM benchmark", "Fast wording scan"),
        ("Android Notification Alert burst handling: 10 rapid notifications processed reliably without dropping alerts", "Instrumentation burst test", "Reliable async queue"),
        ("Android Deduplication LRU/map lookup remains O(1) constant time under 1,000 seen notifications", "CapturedLinkStorage dedup cache", "Zero linear slowdown"),
        ("Android Gradle assembleDebug incremental build time stays fast (< 60s cached)", "Gradle CLI timing", "CI/Dev build speed"),
        ("Android Unit Tests (`testDebugUnitTest`) full suite executes cleanly <= 45s", "Gradle CLI timing", "Fast regression check"),
        ("Android Memory footprint (PSS total) during steady Home + Scanner operation <= 180 MB", "dumpsys meminfo", "Clean memory footprint"),
        ("Android Memory leak check: Rotate Scanner/Result screens 15 times without Bitmap/Context leak", "Configuration changes", "Stable heap usage"),
        ("Android Network payload parsing (Gson) for 200-scan History JSON <= 150ms", "200 ScanDto JSON parse", "Fast deserialization"),
        ("Android OkHttp connection pool reuse cuts consecutive manual scan overhead cleanly", "5 sequential scans", "Reused TLS/TCP socket"),
        ("Android Battery / Wakelock audit: NotificationListener avoids continuous CPU polling loops", "BatteryStats inspection", "Event-driven OS callback only"),
        ("Android Compose Recomposition stability audit on HomeDashboard & ScannerScreen (no infinite animations off-screen)", "Compose layout check", "Bounded Lifecycle animations"),
        ("Android SafeResultScreen & SuspiciousResultScreen initial layout pass <= 150ms", "Navigation transition", "Snappy result reveal"),
        ("Android OTP 6-digit box input focus responsiveness <= 16ms per keypress", "OTPVerificationScreen", "Instantaneous keyboard entry"),
        ("Android Password strength checker updates smoothly on rapid typing without frame drops", "SignUpScreen & ResetPassword", "Zero UI stutter"),
        ("Android Offline fallback transition speed upon airplane-mode trigger <= 300ms", "Airplane mode flip", "Immediate error handling"),
        ("Android App Launch after Boot (NotificationListener rebind readiness) stays lightweight", "OS service bind", "Minimal background footprint"),
        ("Android Share Sheet (`ACTION_SEND`) cold-start deep link into Scanner <= 1800ms", "External Share intent", "Fast share-to-scan readiness"),
        ("Android Clear All History UI update completes cleanly <= 500ms after API 200", "Privacy / History", "Prompt list refresh"),
        ("Android ThreatRadar chart & cards render <= 200ms on device", "ThreatRadarScreen", "Smooth canvas/card draw"),
        ("Android WeeklySecurityReport calculation & UI render <= 250ms", "WeeklySecurityReportScreen", "Fast aggregation"),
        ("Android NotificationAlertManager alert channel posting latency <= 50ms", "NotificationManagerCompat", "Instant phishing alert banner"),
        ("Android Vibration effect execution triggers cleanly without main-thread block", "VibratorCompat", "Prompt haptic feedback"),
        ("Android SecurityTips + Learning + FAQs parallel/fast screen opens <= 500ms", "API content screens", "Snappy educational views"),
        ("Android EditProfile save & Home header refresh completes <= 500ms", "EditProfileScreen", "Prompt profile sync"),
        ("Android Dark/Light theme flip recomposes smoothly without flicker or crash", "SettingsScreen switch", "Clean theme transition"),
        ("Android APK dex method & resource count within clean optimized bounds", "APK analyzer check", "Clean compact build artifact"),
    ]
    for title, metric, target in mob_perf_specs:
        add("Mobile Client Performance", "Android Performance", title, "Android APK / Gradle env", f"1. Measure `{title}` using `{metric}`.\n2. Compare against `{target}` SLA.", metric, f"Meets Android `{target}` goal cleanly.", "Medium", "Low", "Hybrid")

    assert len(cases) == 300, f"Expected 300 performance cases, got {len(cases)}"
    return cases
