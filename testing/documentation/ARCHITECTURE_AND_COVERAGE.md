# Architecture Detection & 1,200-Case QA Coverage Matrix

## 1. Inspected LinkSafe AI System Architecture

| Layer | Detected Technology | Key Verified Files & Entrypoints |
|---|---|---|
| **Mobile App** | Kotlin, Jetpack Compose, Material 3, Retrofit 2, OkHttp, DataStore (`com.example.linksaveai`, `minSdk 24`, `targetSdk 37`) | `app/src/main/java/com/example/linksaveai/` (38 screens in `Screen.kt`, `LinkSafeNotificationService.kt`, `UrlExtractor.kt`, `MessageRiskEvaluator.kt`, `NotificationAlertManager.kt`) |
| **Website Frontend** | React 18.3, Vite 6.0, TypeScript 5.7, Tailwind CSS 3.4, Axios, React Router DOM 7.1 | `web-app/src/routes/AppRoutes.tsx` (19 pages across Guest Auth + Protected Operations, Vite `/linksafe_api` proxy) |
| **PHP Backend API** | PHP 8.2 CLI/Apache, PDO MySQL, bcrypt password hashing, SHA-256 OTP/grant hashing, cURL Threat Intel | `backend/php_api/index.php` (`/api/auth/*`, `/api/scans`, `/api/scans/message`, `/api/incoming-links`, `/api/saved`, `/api/profile`, `/api/settings`, `/api/reports`, `/api/notifications`, `/api/dashboard`, `/api/tips`, `/api/learning`, `/api/faqs`, `/api/intel/status`) |
| **AI/ML Microservice** | Python 3.12, FastAPI, Uvicorn, `onnxruntime`, `Linear SVM ONNX` (`pirocheto/phishing-url-detection`) | `backend/main.py` (`POST /predict`, `GET /health`), `backend/feature_extractor.py`, `backend/model/model.onnx` |
| **Database** | MySQL 8.0 (`linksafe_ai`) | `users`, `user_tokens`, `password_resets`, `scans`, `incoming_links`, `saved_links`, `notifications`, `security_reports`, `user_settings`, `security_tips`, `learning_articles`, `faqs` |

---

## 2. Test Case Distribution Across `Complete_Software_Testing_Suite.xlsx`

### Sheet 1: `Mobile Application Testing` (`MOB-001` to `MOB-300`, 300 cases)
- Install, Splash, Welcome, How It Works & ACTION_SEND intents (`MOB-001`–`MOB-018`)
- Registration validation & complexity checks (`MOB-019`–`MOB-038`)
- Login, Bearer multi-session management & logout (`MOB-039`–`MOB-056`)
- Gmail 6-digit OTP password recovery (`MOB-057`–`MOB-080`)
- Home Dashboard metrics & navigation (`MOB-081`–`MOB-102`)
- Universal URL Scanner, ONNX verdicts, XAI explanations & edge URLs (`MOB-103`–`MOB-155`)
- Message & Link Scanner wording layer + Rules A–E (`MOB-156`–`MOB-185`)
- `LinkSafeNotificationService` (Gmail, WhatsApp, universal packages, vibration alerts, deduplication, Incoming Links CRUD) (`MOB-186`–`MOB-225`)
- Scan History, Saved Links, Alerts, Threat Radar, Report Phishing, Content & Settings (`MOB-226`–`MOB-275`)
- Lifecycle, Rotation, TalkBack accessibility, Compatibility & Stability (`MOB-276`–`MOB-300`)

### Sheet 2: `Website Testing` (`WEB-001` to `WEB-300`, 300 cases)
- App shell routing, Guest/Protected guards & Axios 401 cleanup (`WEB-001`–`WEB-015`)
- Registration (`RegisterPage`) validation & password strength rules (`WEB-016`–`WEB-035`)
- Login (`LoginPage`), multi-tab storage & cross-platform auth (`WEB-036`–`WEB-055`)
- OTP recovery (`/forgot-password`, `/verify-otp`, `/reset-password`) (`WEB-056`–`WEB-075`)
- Dashboard (`DashboardPage`) real KPIs & live sync (`WEB-076`–`WEB-100`)
- Universal Scanner URL & Message modes (`ScannerPage`, `ScanResultView`) (`WEB-101`–`WEB-170`)
- Incoming Links queue (`IncomingLinksPage`) (`WEB-171`–`WEB-190`)
- Scan History & Forensics (`HistoryPage`, `ScanDetailsPage`) (`WEB-191`–`WEB-215`)
- Saved Links, Security Alerts & Threat Radar (`WEB-216`–`WEB-245`)
- Reports, Tips, Learning Center, FAQs & Weekly Report (`WEB-246`–`WEB-270`)
- Settings, Theme toggle, Collapsible Sidebar, Browsers, Viewports, A11y & Resilience (`WEB-271`–`WEB-300`)

### Sheet 3: `Security Testing` (`SEC-001` to `SEC-300`, 300 cases)
- Broken Access Control & Cross-User IDOR (`SEC-001`–`SEC-035`)
- AuthN, BCrypt, CSPRNG Tokens & Mass Assignment (`SEC-036`–`SEC-070`)
- Gmail OTP Hash, Attempt Lockout, Rate Limits & Grant Hygiene (`SEC-071`–`SEC-095`)
- SQL Injection PDO Parameterization (`SEC-096`–`SEC-125`)
- XSS Storage/Reflected/React Escaping (`SEC-126`–`SEC-150`)
- SSRF, Cloud Metadata, Loopback & Offline `.onion` Safety (`SEC-151`–`SEC-185`)
- Security Headers, CORS & Transport Checks (`SEC-186`–`SEC-210`)
- Secret Exposure, PII SMS Non-Storage & Privacy Boundaries (`SEC-211`–`SEC-240`)
- SAST (Bandit, Semgrep, PHP Lint, ONNX Deserialization) & SCA (`SEC-241`–`SEC-270`)
- Mobile MASVS Manifest/Storage/Intents & Rate/Payload Bounds (`SEC-271`–`SEC-300`)

### Sheet 4: `Load and Performance Testing` (`PERF-001` to `PERF-300`, 300 cases)
- Auth, Profile & Public Endpoint Latency (`PERF-001`–`PERF-040`)
- Direct FastAPI Linear SVM ONNX Inference Scaling (`PERF-041`–`PERF-085`)
- End-to-End PHP + ONNX + MySQL URL/Message Pipeline (`PERF-086`–`PERF-135`)
- MySQL Read/Search/Filter/Queue Scalability (`PERF-136`–`PERF-180`)
- Gradual Ramps, Spikes, Soak Plans, Bottlenecks & Recovery (`PERF-181`–`PERF-230`)
- Website Frontend Vitals, Bundle Sizes & Rendering (`PERF-231`–`PERF-265`)
- Android APK Size, Startup TTID, Compose Scrolling & Listener Latency (`PERF-266`–`PERF-300`)
