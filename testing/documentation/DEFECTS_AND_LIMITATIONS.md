# Discovered Application Defects, Hardening Notes & Environment Limitations

All genuine bugs and hardening items uncovered during initial live QA execution, their verified resolutions, and remaining production hardening/environment notes are documented below with factual evidence.

---

## 1. Application Defects Discovered & Resolution Status

### DEF-01 (High — Functional Defect & PDO Error Text Leak): **RESOLVED**
- **Component:** `backend/php_api/controllers/scans.php` & `backend/php_api/models/IncomingLink.php` (`PDO::ATTR_EMULATE_PREPARES => false`)
- **Original Evidence:** Calling `GET /api/scans?search=github` or `?search=' OR 1=1` returned **HTTP 500** leaking `SQLSTATE[HY093]: Invalid parameter number` because native MySQL prepared statements prohibit reusing `:search` multiple times in one SQL query. The same pattern existed in `IncomingLink::getByUser()`.
- **Fix Implemented:** Replaced repeated `:search` placeholders with unique parameters (`:search_url`, `:search_domain` in `scans.php`; `:search_url`, `:search_domain`, `:search_app` in `IncomingLink.php`), logged detailed PDO errors server-side via `error_log(...)`, and removed raw SQLSTATE exception strings from client HTTP 500 payloads. Verified via `php -l` and `run_security_suite.py` (`SEC-DYN-01`, `SEC-DYN-04` Passed).

### DEF-02 (Medium — Access Control Evaluation Order): **RESOLVED**
- **Component:** `backend/php_api/controllers/scans.php` (`handleMessageScan()`)
- **Original Evidence:** Sending an unauthenticated empty POST `{}` to `/api/scans/message` returned **HTTP 400** (`"Message text is required for scanning."`) before enforcing authentication (`401 Unauthorized`).
- **Fix Implemented:** Moved `$userId = resolveScanUserId();` to the entry of `handleMessageScan()` before JSON decoding and payload validation so unauthenticated requests always receive **HTTP 401**. Verified via `run_security_suite.py` (`SEC-DYN-01` Passed).

### DEF-03 (Low/Medium — Missing Pydantic Length Bound on FastAPI `/predict`): **RESOLVED**
- **Component:** `backend/main.py` (`PredictRequest.url`)
- **Original Evidence:** Sending `{"url": "a" * 2100}` to `POST http://127.0.0.1:8000/predict` returned **HTTP 200** instead of HTTP `422 Unprocessable Entity`.
- **Fix Implemented:** Enforced `Field(..., min_length=1, max_length=2048)` on `PredictRequest.url` in `backend/main.py` so oversized inputs fail at the ASGI/Pydantic boundary with HTTP `422`. Verified via `run_security_suite.py` (`SEC-DYN-09` Passed).

### DEF-04 (Low/Info — HTTP Security Headers & Wildcard CORS in Development Config): **OPEN HARDENING ITEM**
- **Components:** `backend/php_api/config/cors.php` & Apache production vhost configuration
- **Evidence:** Development API responses (`GET /api/faqs`, `GET /api/health`) emit `Access-Control-Allow-Origin: *` for local Vite/Android emulator development convenience and omit production reverse-proxy headers (`X-Content-Type-Options`, `X-Frame-Options`, `Content-Security-Policy`, `Strict-Transport-Security`).
- **Recommended Action:** Configure explicit allowed origin(s) and defensive security headers on the production web server before public internet deployment.

---

## 2. Test Execution Environment Constraints

- **Physical Android Device / Appium Server:** When no Android device/emulator or Appium server (`127.0.0.1:4723`) is attached (e.g., GitHub-hosted Ubuntu runners without KVM), `test_mobile_appium_e2e.py` skips cleanly instead of falsely reporting Pass. Local UiAutomator2 execution is configured via `testing/mobile/package.json` (`appium@^2.15.0`) and `testing/mobile/config/appium_caps.json`.
- **External Threat Intelligence & Live Gmail SMTP:** Local/CI automated suites avoid triggering external live Gmail inboxes or external rate-limited Safe Browsing / VirusTotal quota calls unless explicitly configured in `.env`.
- **Single-Host Workstation Load Ceiling:** Local performance tests run capped at <= 10 VUs because Apache, MySQL, FastAPI, Vite, Android Emulator, and Python runners share one workstation CPU. Use `workflow_dispatch` on GitHub Actions or a dedicated staging server for heavier load runs.
