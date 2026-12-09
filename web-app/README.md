# LinkSafe AI — Web Application (`web-app/`)

Modern React + TypeScript + Vite web portal for **LinkSafe AI**, sharing the exact existing **PHP REST APIs**, **MySQL (`linksafe_ai`) database**, and **Python FastAPI Linear SVM (ONNX) microservice** with the native Android application.

---

## 1. Project Overview & Architecture

```text
┌─────────────────────────────┐
│  Android App (Kotlin/Compose)│
└──────────────┬──────────────┘
               │
               ▼  Bearer Token Auth (/linksafe_api/api/*)
┌─────────────────────────────┐      ┌────────────────────────────────────┐
│  PHP 8 REST API (XAMPP)     │◄────►│ MySQL 8 (linksafe_ai — 10 tables)  │
│  controllers/ + api/        │      └────────────────────────────────────┘
└──────────────┬──────────────┘
               ▲
               │  Vite Dev Proxy (/linksafe_api -> http://127.0.0.1)
┌──────────────┴──────────────┐      ┌────────────────────────────────────┐
│  React + Vite Web App       │      │ FastAPI ONNX Microservice (:8000)  │
│  (web-app/)                 │      │ pirocheto/phishing-url-detection   │
└─────────────────────────────┘      └────────────────────────────────────┘
```

- **Zero Backend / Android Modifications:** All existing Android (`app/`), PHP (`backend/php_api/`), Python ML (`backend/`), and MySQL schemas were kept completely untouched.

---

## 2. Technology Stack

- **Frontend Framework:** React 18, TypeScript, Vite 6
- **Styling & UI:** Tailwind CSS v3 (Dual Light/Dark Cyber Theme matching `Color.kt` / `Theme.kt`), Lucide React icons
- **Routing:** React Router DOM v7 with route-level `React.lazy` + `Suspense` code splitting
- **Networking:** Axios with centralized Bearer token interceptor & automatic `401` session expiry cleanup
- **Backend / ML / DB Reused:** PHP REST API (`http://127.0.0.1/linksafe_api`), MySQL 8 (`linksafe_ai`), FastAPI Linear SVM ONNX (`127.0.0.1:8000`)

---

## 3. Folder Structure

```text
web-app/
├── .env / .env.example          # VITE_API_BASE_URL=/linksafe_api
├── vite.config.ts               # Vite proxy -> http://127.0.0.1
├── tailwind.config.js           # LinkSafe Cyber Light & Dark palette
└── src/
    ├── components/
    │   ├── ui.tsx               # CyberCard, CyberButton, VerdictBadge, ConfirmDialog, LoadingSkeleton
    │   └── ScanResultView.tsx   # Telemetry, URL Characteristics, XAI Reasoning, Actions
    ├── hooks/
    │   └── useDebounce.ts       # Debounced history search
    ├── layouts/
    │   └── AppLayout.tsx        # Responsive Desktop Sidebar + Mobile Drawer + Theme Toggle
    ├── pages/                   # Route-split feature pages
    │   ├── LoginPage.tsx, RegisterPage.tsx, ForgotPasswordPage.tsx, ResetPasswordPage.tsx
    │   ├── DashboardPage.tsx, ScannerPage.tsx, ScanDetailsPage.tsx
    │   ├── HistoryPage.tsx, AlertsPage.tsx, RadarPage.tsx
    │   ├── SavedLinksPage.tsx, ReportsPage.tsx
    │   └── TipsPage.tsx, LearningPage.tsx, FaqsPage.tsx, SettingsPage.tsx
    ├── routes/AppRoutes.tsx
    ├── services/
    │   ├── apiClient.ts         # Axios instance, Bearer interceptor, error helper
    │   ├── authService.ts
    │   └── domainServices.ts
    ├── store/                   # AuthContext, ThemeContext, ToastContext
    ├── types/index.ts
    └── utils/url.ts
```

---

## 4. Android vs. Web Feature Parity

| Feature Module | Android App | Web App (`web-app/`) |
|---|---|---|
| Login / Register / Forgot & Reset Password | Yes | Yes (`/login`, `/register`, `/forgot-password`, `/reset-password`) |
| Dashboard Score, Weekly Chart & Universal Scanner Shortcut | Yes | Yes (`/dashboard`) |
| Universal URL & Message Scanner (auto URL vs SMS detection, multi-URL, `.onion`, XAI) | Yes | Yes (`/scanner`, `/scans/:id`) |
| Scan History (Filter, Search, Delete, Clear All) | Yes | Yes (`/history`) |
| Security Alerts (`/api/notifications` sync, Read/Clear) | Yes | Yes (`/alerts`) |
| Threat Radar & Intel Engine Status | Yes | Yes (`/radar`) |
| Saved Links Bookmarks (`POST/GET/DELETE /api/saved`) | Yes | Yes (`/saved`) |
| Report Suspicious Link & Status Tracking | Yes | Yes (`/reports`) |
| Security Tips, Learning Center & FAQs | Yes | Yes (`/tips`, `/learning`, `/faqs`) |
| Profile Update & Theme / Preference Sync | Yes | Yes (`/settings`) |
| Passive OS `NotificationListenerService` & `ACTION_SEND` | Native Android Only | Browser sandbox limitation documented on `/radar` |

---

## 5. AI / ML Integration Note

LinkSafe AI uses the pre-trained **Linear SVM ONNX** phishing model (`pirocheto/phishing-url-detection`) served by Python FastAPI and orchestrated by PHP `UrlAnalyzer` + `ThreatIntelService`, returning structured URL characteristics and Explainable AI (`xai_reasons`). No separate Small Language Model (SLM) or RAG pipeline exists in the backend.

---

## 6. Installation & Execution

```bash
cd web-app
npm install
npm run dev
```

- Opens on `http://localhost:5173`.
- Ensure XAMPP **Apache + MySQL** and the Python FastAPI service (`uvicorn main:app --host 127.0.0.1 --port 8000` in `backend/`) are running.

### Production Build

```bash
npm run build
```

Deploy the generated `dist/` folder behind your web server / reverse proxy forwarding `/linksafe_api` to your PHP backend over HTTPS.

---

## 7. Known Limitations

1. **Browser OS Constraints:** Web browsers cannot intercept Android OS notifications (`NotificationListenerService`) or register as an Android `ACTION_SEND` Sharesheet target.
2. **Clipboard Access:** Clicking "Paste" in the scanner uses `navigator.clipboard.readText()`, which requires HTTPS or `localhost` browser permission.
3. **Production Deployment:** Configure `VITE_API_BASE_URL` cleanly and serve PHP + FastAPI behind TLS certificates for non-local deployments.
