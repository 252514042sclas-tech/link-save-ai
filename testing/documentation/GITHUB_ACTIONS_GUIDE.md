# GitHub Actions CI/CD Integration Guide

All four QA workflows reside under `.github/workflows/` and integrate cleanly with `https://github.com/252514042sclas-tech/link-save-ai.git` (`main` branch):

| Workflow Name | File | Automatic Triggers | Manual Dispatch Inputs | Stack Spin-Up in CI | Artifacts Uploaded |
|---|---|---|---|---|---|
| **Mobile Application Automated Testing** | `.github/workflows/mobile-testing.yml` | Push/PR on `app/**`, `testing/mobile/**`, `backend/**` | `run_appium_emulator` (`false`/`true`) | MySQL 8 container + FastAPI ONNX + PHP 8.2 + Gradle 17 | `testing/mobile/reports/`, JUnit test-results, `app-debug.apk` |
| **Website Automated Testing** | `.github/workflows/website-testing.yml` | Push/PR on `web-app/**`, `testing/website/**`, `backend/php_api/**` | Standard `workflow_dispatch` | MySQL 8 + FastAPI ONNX + PHP 8.2 + Vite + Playwright Chromium | `testing/website/reports/`, HTML report, failure screenshots |
| **Security and Vulnerability Testing** | `.github/workflows/security-testing.yml` | Push/PR on `backend/**`, `web-app/**`, `app/**`, `testing/security/**` | `run_heavy_zap_trivy` (`true`/`false`) | MySQL 8 + FastAPI ONNX + PHP 8.2 + Bandit + PHP Lint + Trivy | `testing/security/reports/` (HTML, JSON, XML, CSV, XLSX, Trivy JSON) |
| **Load and Performance Testing** | `.github/workflows/performance-testing.yml` | Push/PR on `testing/performance/**`, `backend/**` (3-VU safe smoke) + Manual `workflow_dispatch` | `max_vus` (`3`/`5`/`10`), `run_k6_profile` | MySQL 8 + FastAPI ONNX + PHP 8.2 + k6 (dispatch) + Python Runner | `testing/performance/reports/` (latency metrics + k6 summary) |

## Optional GitHub Repository Secrets

The workflows provision local disposable MySQL/PHP/FastAPI instances inside each runner automatically so PR/push checks succeed zero-config. If you want workflows to target an external staging URL or pre-seeded QA account instead, configure:

- `CI_MYSQL_PASSWORD` (optional MySQL container password override)
- `LINKSAFE_API_BASE_URL` (optional staging PHP API URL)
- `LINKSAFE_TEST_EMAIL` / `LINKSAFE_TEST_PASSWORD` (optional staging test account credentials; never use real user credentials)
