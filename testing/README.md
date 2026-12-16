# LinkSafe AI – Complete Automated Software Testing, Security & Performance Framework

An isolated, production-quality QA automation, security auditing, performance benchmarking, and Excel test management suite built specifically for the **LinkSafe AI** ecosystem (**Kotlin/Compose Android App**, **React/Vite Website**, **PHP 8 REST API**, **MySQL 8 Database**, and **Python FastAPI + Linear SVM ONNX Microservice**).

> **Project Safety Guarantee:** All testing scripts, configurations, Page Objects, and reports are isolated under `testing/` and `.github/workflows/`. Zero application source files, UI components, or MySQL schemas are modified.

---

## 1. Directory Architecture

```text
testing/
├── README.md                                 # Setup, execution & troubleshooting guide
├── pytest.ini                                # Shared Pytest markers & discovery config
├── .env.example                              # Environment variable template (never commit .env)
├── requirements.txt                          # Isolated Python QA dependencies
├── shared_reporter.py                        # Multi-format reporter (HTML, JSON, XML, CSV, XLSX) with secret redaction
├── test-cases/
│   ├── generate_test_suite_workbook.py       # Generator & validator for all 1,200 unique cases
│   └── Complete_Software_Testing_Suite.xlsx  # 5-sheet Excel test management workbook (1,200 cases)
├── test-data/
│   ├── test_urls.json                        # Safe, Phishing, Demo, .onion, SSRF & Malformed URL fixtures
│   ├── test_messages.json                    # Message Scanner wording & multi-URL parity fixtures (Tests A–G)
│   ├── security_payloads.json                # Non-destructive SQLi, XSS, SSRF & traversal probes
│   └── performance_profiles.json             # Controlled VU profiles & local safety limits
├── mobile/
│   ├── config/                               # Appium UiAutomator2 capabilities & Android device matrix
│   ├── pages/                                # Page Object Models (Login, OTP, Dashboard, Scanner, History, Incoming, Settings)
│   ├── tests/                                # Contract parity tests + Gradle JUnit runner + Appium UI E2E tests
│   ├── run_mobile_tests.py                   # Mobile QA orchestrator
│   └── reports/                              # Generated HTML, JSON, JUnit XML, CSV, XLSX mobile reports
├── website/
│   ├── package.json                          # @playwright/test + TypeScript setup
│   ├── playwright.config.ts                  # Desktop & mobile viewport Playwright configuration
│   ├── config/env.ts                         # Ephemeral QA user lifecycle helpers & JSON fixture loaders
│   ├── pages/                                # Playwright TypeScript Page Objects
│   ├── tests/                                # Smoke, Auth/OTP, Scanner/ONNX, and Operations E2E specs
│   └── reports/                              # Generated Playwright JSON, JUnit XML & HTML reports
├── security/
│   ├── configurations/                       # OWASP ZAP, Semgrep, MobSF, and Trivy configs
│   ├── scanners/                             # Bandit/PHP/Secret SAST + Safe Dynamic OWASP API Audit
│   └── reports/                              # Generated HTML, JSON, JUnit XML, CSV, XLSX security reports
├── performance/
│   ├── scenarios/k6_api_load.js              # Staged k6 script
│   ├── scripts/locustfile.py                 # Locust virtual user behavior simulation
│   ├── scripts/run_performance_suite.py      # Controlled concurrent Python load & artifact size runner
│   └── reports/                              # Generated latency percentile & throughput reports
└── documentation/
    ├── ARCHITECTURE_AND_COVERAGE.md          # Detected LinkSafe AI architecture & 1,200-case breakdown
    ├── GITHUB_ACTIONS_GUIDE.md               # CI/CD workflows, secrets & artifact details
    └── DEFECTS_AND_LIMITATIONS.md            # Security hardening notes & environment limitations
```

---

## 2. Prerequisites & Local Environment Setup

### Required Tools
- **Python 3.12+** (isolated venv at `testing/.venv`)
- **Node.js 20+ & npm** (for Playwright QA in `testing/website`)
- **PHP 8.2+ CLI & Apache + MySQL 8** (e.g., XAMPP serving `/linksafe_api` and `linksafe_ai` DB)
- **JDK 17** (for `./gradlew testDebugUnitTest` & `./gradlew assembleDebug`)
- **Optional:** Google Chrome / Chromium (Playwright), Android SDK `adb` + Appium 2 (`UiAutomator2`) for physical device/emulator E2E, `k6` CLI for running `k6_api_load.js` directly.

### Setup Commands

1. **Create Isolated Python QA Virtual Environment (Windows PowerShell):**
   ```powershell
   python -m venv testing\.venv
   .\testing\.venv\Scripts\pip.exe install -r testing\requirements.txt
   ```

2. **Install Website Playwright Suite:**
   ```powershell
   cd testing\website
   npm install
   npx playwright install chromium   # Only needed if Chrome channel is unavailable
   ```

3. **Configure QA Environment Variables (Optional):**
   ```powershell
   Copy-Item testing\.env.example testing\.env
   ```
   > By default, automated API/UI suites dynamically register an ephemeral `@example.org` QA account, isolate all scans/notifications under that user ID, clean up records cleanly, and revoke the session token on exit.

4. **Ensure Local Services Are Running:**
   - MySQL (`127.0.0.1:3306`, database `linksafe_ai`)
   - Apache/PHP (`http://127.0.0.1/linksafe_api`)
   - FastAPI ONNX Microservice (`cd backend; python -m uvicorn main:app --host 127.0.0.1 --port 8000`)
   - Vite Web Dev Server (`cd web-app; npm run dev -- --host`)

---

## 3. Running Each Testing Suite

### Generate / Verify the 1,200-Case Excel Workbook
```powershell
.\testing\.venv\Scripts\python.exe testing\test-cases\generate_test_suite_workbook.py
```
Outputs: `testing\test-cases\Complete_Software_Testing_Suite.xlsx`

### A. Mobile Testing (Gradle Units + Backend Contracts + Appium POM)
```powershell
# Full run (Gradle JUnit4 tests + Manifest/Permission checks + Live API contracts + Appium if attached)
.\testing\.venv\Scripts\python.exe testing\mobile\run_mobile_tests.py

# Fast API/Manifest contract checks only
.\testing\.venv\Scripts\python.exe testing\mobile\run_mobile_tests.py --contracts-only
```
Reports saved to `testing/mobile/reports/mobile_suite_report.{html,json,xml,csv,xlsx}`.

### B. Website Testing (Playwright TypeScript + Chromium/Chrome)
```powershell
cd testing\website
npm run typecheck
npx playwright test --project=chromium-desktop
npx playwright test tests/smoke.spec.ts --project=chromium-desktop
```
Reports saved to `testing/website/playwright-report/index.html`, `reports/website-results.json`, and `reports/website-junit.xml`. Failure screenshots/traces save under `testing/website/test-results/`.

### C. Security & Vulnerability Testing (SAST + SCA + Safe Local OWASP API Audit)
```powershell
.\testing\.venv\Scripts\python.exe testing\security\scanners\run_security_suite.py
```
Executes:
- Bandit SAST (`backend/*.py`)
- PHP 8.2 `php -l` & dangerous execution sink scan (`backend/php_api/**/*.php`)
- Git secret leak audit + Android MASVS `AndroidManifest.xml` check + React XSS sink check
- `npm audit` dependency check
- Safe local API checks: 401 auth gates, cross-user IDOR isolation, SQLi parameterization, SSRF/protocol/`.onion` blocks, `.env`/log/git exposure probes, SMS PII non-storage check, HTTP security headers audit, FastAPI `422` validation.

Reports saved to `testing/security/reports/security_audit_report.{html,json,xml,csv,xlsx}`.

### D. Load and Performance Testing
```powershell
# Controlled Python Concurrent Benchmark (p50/p90/p95/p99, RPS, APK & JS Bundle Budgets)
.\testing\.venv\Scripts\python.exe testing\performance\scripts\run_performance_suite.py

# Optional k6 staged benchmark (if k6 CLI installed)
k6 run -e API_BASE=http://127.0.0.1/linksafe_api -e ML_BASE=http://127.0.0.1:8000 testing/performance/scenarios/k6_api_load.js

# Optional Locust headless benchmark (5 VUs for 20s)
.\testing\.venv\Scripts\locust.exe -f testing\performance\scripts\locustfile.py --headless -u 5 -r 1 -t 20s --host http://127.0.0.1
```
Reports saved to `testing/performance/reports/performance_report.{html,json,xml,csv,xlsx}`.

### Pytest Unified Discovery Check
```powershell
cd testing
.\.venv\Scripts\pytest.exe --collect-only
```

---

## 4. Interpreting Reports & Excel Workbook

- **`Complete_Software_Testing_Suite.xlsx`**: Open in Microsoft Excel or LibreOffice Calc. All **1,200 test cases** (`MOB-001..300`, `WEB-001..300`, `SEC-001..300`, `PERF-001..300`) initialize with `Execution Status = Not Executed`. As manual/hybrid cycles are logged into column `K`, the `Summary Dashboard` sheet automatically recalculates total executed, pass percentages (`Passed / Executed`), and visual progress bars (`█░`).
- **Sensitive Data Handling:** `shared_reporter.py` strips Bearer tokens, passwords, and secrets before writing JSON/CSV/XML/HTML/XLSX report outputs.

---

## 5. GitHub Actions Workflows

Four workflows exist in `.github/workflows/`:
1. `.github/workflows/mobile-testing.yml`
2. `.github/workflows/website-testing.yml`
3. `.github/workflows/security-testing.yml`
4. `.github/workflows/performance-testing.yml`

See [documentation/GITHUB_ACTIONS_GUIDE.md](documentation/GITHUB_ACTIONS_GUIDE.md) and [documentation/DEFECTS_AND_LIMITATIONS.md](documentation/DEFECTS_AND_LIMITATIONS.md) for CI triggers, secrets, and known hardware/device requirements.
