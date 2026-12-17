# GitHub Actions CI/CD Integration Guide

All modular QA, Vulnerability, CodeQL, k6, and Regression workflows reside under `.github/workflows/` on `https://github.com/252514042sclas-tech/link-save-ai.git` (`main` branch):

| Workflow Name | File | Triggers | Stack Spin-Up in CI | Artifacts Uploaded |
|---|---|---|---|---|
| **Backend API & Unit Testing** | `.github/workflows/backend-testing.yml` | Push/PR on `backend/**`, `testing/api/**`, `workflow_dispatch` | MySQL 8 + PHP 8.2 + FastAPI ONNX + Pytest (`test_backend_api_full.py`) | `backend-api-reports` (`api-junit.xml`, `api-report.html`) |
| **Mobile Application Automated Testing** | `.github/workflows/mobile-testing.yml` | Push/PR on `app/**`, `testing/mobile/**`, `backend/**`, `workflow_dispatch` | JDK 25 + Gradle (`testDebugUnitTest`, `assembleDebug`, `lintDebug`) + Contracts + Optional Appium Emulator | `mobile-qa-reports-and-apk` (`app-debug.apk`, lint HTML, mobile reports) |
| **Website Automated Testing** | `.github/workflows/website-testing.yml` | Push/PR on `web-app/**`, `testing/website/**`, `backend/**`, `workflow_dispatch` | Node 22 + Vite + MySQL 8 + PHP 8.2 + FastAPI + **Selenium Chrome E2E** + Playwright | `website-playwright-reports` (`selenium-junit.xml`, `selenium-report.html`, Playwright reports) |
| **Security and Vulnerability Testing** | `.github/workflows/security-testing.yml` | Push/PR on `backend/**`, `web-app/**`, `app/**`, `testing/security/**`, `workflow_dispatch` | Bandit, `detect-secrets`, `pip-audit`, `npm audit`, `mobsfscan`, Dynamic OWASP Checks, **OWASP ZAP Baseline**, Trivy FS | `security-audit-reports` (`security_audit_report.*`, `zap-api-report.*`, `trivy-report.json`) |
| **CodeQL SAST Analysis** | `.github/workflows/codeql.yml` | Push/PR on `main`, `workflow_dispatch` | GitHub CodeQL v4 matrix (`python`, `javascript-typescript`, `java-kotlin` manual `./gradlew compileDebugKotlin`) | CodeQL Security Alerts / SARIF |
| **Load and Performance Testing** | `.github/workflows/performance-testing.yml` | Push/PR on `testing/performance/**`, `backend/**`, `web-app/**`, `workflow_dispatch` | MySQL 8 + PHP 8.2 + FastAPI + Vite Preview + Python Load Runner + **k6** (`k6_api_load.js`) | `performance-benchmark-reports` (`performance_report.*`, `k6-summary.json`) |
| **Full Regression & 300-Case Excel Validation** | `.github/workflows/regression-testing.yml` | Push/PR on `testing/**`, `.github/workflows/**`, `app/**`, `web-app/**`, `backend/**`, `workflow_dispatch` | Python 3.12 + openpyxl + Pytest (`test_excel_300_validation.py` + YAML check) | `regression-validation-reports` (`regression-junit.xml`, `Complete_Software_Testing_Suite.xlsx`) |

## Optional GitHub Repository Secrets

Workflows spin up ephemeral MySQL/PHP/FastAPI instances inside each GitHub runner automatically and generate disposable `@example.org` QA accounts so zero real credentials or production secrets are ever exposed.
- `CI_MYSQL_PASSWORD` (optional MySQL container password override)
- `LINKSAFE_API_BASE_URL` (optional staging PHP API URL)
- `LINKSAFE_TEST_EMAIL` / `LINKSAFE_TEST_PASSWORD` (optional staging test account credentials)
