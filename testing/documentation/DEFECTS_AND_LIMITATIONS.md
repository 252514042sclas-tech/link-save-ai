# Discovered Application Defects, Hardening Notes & Environment Limitations

Per strict non-modification requirements, application source files were **not** altered while building the testing framework. All genuine bugs and hardening items uncovered during live suite execution are documented below with factual evidence.

---

## 1. Real Application Defects Discovered During QA Execution

### DEF-01 (High — Functional Defect & PDO Error Text Leak): `GET /api/scans?search=...` Fails With HTTP 500 `SQLSTATE[HY093]`
- **Component:** `backend/php_api/controllers/scans.php` (lines 307–308) + `backend/php_api/config/database.php` (`PDO::ATTR_EMULATE_PREPARES => false`)
- **Evidence:** Calling `GET /api/scans?search=github` or `GET /api/scans?search=' OR 1=1` with a valid Bearer token returned **HTTP 500**:
  `{"success":false,"message":"Failed to retrieve scan history: SQLSTATE[HY093]: Invalid parameter number","error":"Failed to retrieve scan history: SQLSTATE[HY093]: Invalid parameter number"}`
- **Root Cause:** Native MySQL prepared statements (`ATTR_EMULATE_PREPARES => false`) do not allow reusing the same named parameter `:search` twice in the same SQL statement (`(s.original_url LIKE :search OR s.domain LIKE :search)`), while `$params` binds `:search` once.
- **Security Impact:** Leaks raw SQLSTATE exception strings in the API error payload and breaks History search whenever `?search=` is passed.
- **Recommended Fix:** Bind distinct parameters `:search_url` and `:search_domain` cleanly and avoid exposing raw PDO exception messages in production JSON error responses.

### DEF-02 (Medium — Access Control Evaluation Order): Unauthenticated `POST /api/scans/message` Returns HTTP 400 Before Auth Gate
- **Component:** `backend/php_api/controllers/scans.php` (`handleMessageScan()`, lines 365–377)
- **Evidence:** Sending an unauthenticated empty POST `{}` to `/api/scans/message` returned **HTTP 400** (`"Message text is required for scanning."`) instead of **HTTP 401 Unauthorized**.
- **Root Cause:** Input validation executes before `resolveScanUserId()` (`AuthMiddleware::requireAuth()`). (Requests with a non-empty message still hit 401.)
- **Recommended Fix:** Call `resolveScanUserId()` at the very top of `handleMessageScan()` before parsing or validating user input.

### DEF-03 (Low/Medium — Missing Pydantic Length Bound on FastAPI `/predict`): Oversized >2048-Char URL Returns HTTP 200
- **Component:** `backend/main.py` (`PredictRequest`, line 119)
- **Evidence:** Sending `{"url": "a" * 2100}` to `POST http://127.0.0.1:8000/predict` returned **HTTP 200** instead of HTTP `422 Unprocessable Entity` schema validation rejection.
- **Recommended Fix:** Add `max_length=2048` on `PredictRequest.url` in Pydantic `Field(...)` to enforce bounded input size at the ASGI boundary.

### DEF-04 (Low/Info — HTTP Security Headers & Wildcard CORS in Development Config)
- **Components:** `backend/php_api/config/cors.php` & Apache configuration
- **Evidence:** `GET /api/faqs` returns `Access-Control-Allow-Origin: *` and omits `X-Content-Type-Options`, `X-Frame-Options`, `Content-Security-Policy`, and `Strict-Transport-Security`.
- **Recommended Fix:** Configure explicit allowed origin(s) and defensive security headers on the production web server before public internet deployment.

---

## 2. Test Execution Environment Constraints

- **Physical Android Device / Appium Server:** When no Android device/emulator or Appium server (`127.0.0.1:4723`) is attached locally, `test_mobile_appium_e2e.py` skips gracefully (`Skipped`) instead of falsely reporting Pass. Gradle Kotlin unit tests, Manifest checks, and Live Mobile-Backend Contract parity tests execute directly without an emulator.
- **External Threat Intelligence & Live Gmail SMTP:** Local/CI automated suites avoid triggering external live Gmail inboxes or external rate-limited Safe Browsing / VirusTotal quota calls unless explicitly configured in `.env`.
- **Single-Host Workstation Load Ceiling:** Local performance tests run capped at <= 10 VUs because Apache, MySQL, FastAPI, Vite, and Python runners share one workstation CPU. Use `workflow_dispatch` on GitHub Actions or a dedicated staging server for heavier load runs.
